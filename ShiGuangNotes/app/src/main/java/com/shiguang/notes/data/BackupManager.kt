package com.shiguang.notes.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.first

/** 备份 JSON 结构（FR-4）：含笔记 + 分类标签定义及绑定关系 */
@Serializable
data class BackupData(
    val version: Int = 2,
    val exportedAt: Long,
    val notes: List<BackupNote>,
    val categories: List<BackupCategory>,
    val tags: List<BackupTag>,
    val bindings: List<NoteTagCrossRef>
)

@Serializable
data class BackupNote(
    val id: Long,
    val content: String,
    val source: String? = null,
    val author: String? = null,
    val thought: String? = null,
    val categoryId: Long? = null,
    val hearts: Int = 0,
    val createdAt: Long,
    val updatedAt: Long
)

@Serializable
data class BackupCategory(val id: Long, val name: String, val createdAt: Long)

@Serializable
data class BackupTag(val id: Long, val name: String, val createdAt: Long)

object BackupManager {

    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    /** 导出全部数据到 cache/exports，返回文件对象 */
    suspend fun export(context: Context): File = withContext(Dispatchers.IO) {
        val db = AppDatabase.get(context)
        val notes = db.noteDao().getAllOnce()
        val categories = db.categoryDao().observeAll().first()
        val tags = db.tagDao().observeAll().first()
        val bindings = db.crossRefDao().getAll()

        val data = BackupData(
            version = 2,
            exportedAt = System.currentTimeMillis(),
            notes = notes.map {
                BackupNote(it.id, it.content, it.source, it.author, it.thought,
                    it.categoryId, it.hearts, it.createdAt, it.updatedAt)
            },
            categories = categories.map { BackupCategory(it.id, it.name, it.createdAt) },
            tags = tags.map { BackupTag(it.id, it.name, it.createdAt) },
            bindings = bindings
        )

        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val stamp = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.US)
            .format(java.util.Date())
        val file = File(dir, "shiguang_backup_$stamp.json")
        file.writeText(json.encodeToString(data), Charsets.UTF_8)
        file
    }

    /** 解析备份文件 */
    fun parse(text: String): BackupData = json.decodeFromString(text)

    /**
     * 合并导入：按「创建时间 + 正文」幂等去重（方案 §5.4）。
     * 分类/标签按名字合并；返回导入的新笔记数。
     */
    suspend fun mergeImport(context: Context, data: BackupData): Int =
        withContext(Dispatchers.IO) {
            val db = AppDatabase.get(context)
            var imported = 0

            // 分类按名合并（已存在则复用其 id，无论新旧都建立映射）
            val catIdMap = mutableMapOf<Long, Long>()
            for (bc in data.categories) {
                val existing = db.categoryDao().getByName(bc.name)
                val mappedId = existing?.id ?: db.categoryDao().insert(
                    Category(name = bc.name, createdAt = bc.createdAt)
                )
                if (mappedId > 0) catIdMap[bc.id] = mappedId
            }

            // 标签按名合并
            val tagIdMap = mutableMapOf<Long, Long>()
            for (bt in data.tags) {
                val existing = db.tagDao().getByName(bt.name)
                val mappedId = existing?.id ?: db.tagDao().insert(
                    Tag(name = bt.name, createdAt = bt.createdAt)
                )
                if (mappedId > 0) tagIdMap[bt.id] = mappedId
            }

            // 笔记按 (createdAt, content) 去重
            val existingKeys = db.noteDao().getAllOnce()
                .map { "${it.createdAt}|${it.content}" }.toHashSet()

            // 备份笔记 id -> 绑定记录，避免每条笔记都全量过滤
            val bindingsByNote = data.bindings.groupBy { it.noteId }

            for (bn in data.notes) {
                val key = "${bn.createdAt}|${bn.content}"
                if (key in existingKeys) continue
                val newNoteId = db.noteDao().insert(
                    Note(
                        content = bn.content, source = bn.source, author = bn.author,
                        thought = bn.thought,
                        categoryId = bn.categoryId?.let { catIdMap[it] },
                        hearts = bn.hearts,
                        createdAt = bn.createdAt, updatedAt = bn.updatedAt
                    )
                )
                imported++
                existingKeys.add(key)
                // 绑定标签（用插入后真实的 noteId + 映射后的 tagId）
                bindingsByNote[bn.id]?.forEach { ref ->
                    tagIdMap[ref.tagId]?.let { mappedTagId ->
                        db.crossRefDao().insertAll(listOf(NoteTagCrossRef(newNoteId, mappedTagId)))
                    }
                }
            }
            imported
        }

    /** 覆盖导入：清空后全量写入。清空走 suspend 事务方法，避免在主线程访问数据库 */
    suspend fun overwriteImport(context: Context, data: BackupData): Int =
        withContext(Dispatchers.IO) {
            val db = AppDatabase.get(context)
            db.noteDao().clearAllData()
            mergeImport(context, data)
        }
}

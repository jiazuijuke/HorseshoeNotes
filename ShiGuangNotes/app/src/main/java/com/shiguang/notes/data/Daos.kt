package com.shiguang.notes.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {

    // ---------- 查询 ----------
    @Query("""
        SELECT * FROM notes
        WHERE (:query = '' OR content LIKE '%' || :query || '%'
               OR IFNULL(source,'') LIKE '%' || :query || '%'
               OR IFNULL(author,'') LIKE '%' || :query || '%'
               OR IFNULL(thought,'') LIKE '%' || :query || '%')
        ORDER BY createdAt DESC
    """)
    fun observeAll(query: String = ""): Flow<List<Note>>

    @Query("SELECT * FROM notes WHERE categoryId = :categoryId ORDER BY createdAt DESC")
    fun observeByCategory(categoryId: Long): Flow<List<Note>>

    @Query("SELECT * FROM notes WHERE categoryId IS NULL ORDER BY createdAt DESC")
    fun observeUncategorized(): Flow<List<Note>>

    @Query("""
        SELECT notes.* FROM notes
        JOIN note_tag_cross_ref ON notes.id = note_tag_cross_ref.noteId
        WHERE note_tag_cross_ref.tagId = :tagId
        ORDER BY notes.createdAt DESC
    """)
    fun observeByTag(tagId: Long): Flow<List<Note>>

    /** 落花榜：仅有心的笔记上榜，心数降序；同数按保存时间更早的在前 */
    @Query("SELECT * FROM notes WHERE hearts > 0 ORDER BY hearts DESC, createdAt ASC")
    fun observeRanking(): Flow<List<Note>>

    /** 送花：原子自增，避免读改写竞争 */
    @Query("UPDATE notes SET hearts = hearts + 1 WHERE id = :id")
    suspend fun incrementHeart(id: Long)

    /** 重置落花榜：一条语句清空所有花数，不动正文/分类/标签 */
    @Query("UPDATE notes SET hearts = 0")
    suspend fun resetHearts()

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun getById(id: Long): Note?

    @Query("SELECT * FROM notes ORDER BY createdAt ASC")
    suspend fun getAllOnce(): List<Note>

    @Query("SELECT COUNT(*) FROM notes")
    fun observeCount(): Flow<Int>

    /** 批量取笔记分类名（漫游卡片展示用） */
    @Query("""
        SELECT notes.id AS noteId, categories.name AS name
        FROM notes
        JOIN categories ON categories.id = notes.categoryId
        WHERE notes.id IN (:noteIds)
    """)
    suspend fun getCategoryNamesForNotes(noteIds: List<Long>): List<NoteCategoryName>

    // ---------- 写入 ----------
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: Note): Long

    @Update
    suspend fun update(note: Note)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteById(id: Long)

    // ---------- 覆盖导入用：清空全表（单事务）----------
    @Query("DELETE FROM note_tag_cross_ref")
    suspend fun clearAllBindings()

    @Query("DELETE FROM notes")
    suspend fun clearAllNotes()

    @Query("DELETE FROM categories")
    suspend fun clearAllCategories()

    @Query("DELETE FROM tags")
    suspend fun clearAllTags()

    /** 覆盖导入前清空全部数据；suspend + @Transaction 保证在 Room 事务线程原子执行，不碰主线程 */
    @Transaction
    suspend fun clearAllData() {
        clearAllBindings()
        clearAllNotes()
        clearAllCategories()
        clearAllTags()
    }
}

@Dao
interface CategoryDao {

    @Query("SELECT * FROM categories ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<Category>>

    @Query("SELECT * FROM categories WHERE name = :name LIMIT 1")
    suspend fun getByName(name: String): Category?

    @Query("SELECT * FROM categories WHERE name COLLATE NOCASE = :name LIMIT 1")
    suspend fun getByNameCI(name: String): Category?

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun getById(id: Long): Category?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(category: Category): Long

    @Update
    suspend fun update(category: Category)

    /** 删分类：绑定它的笔记转未分类（FR-5 级联策略） */
    @Transaction
    suspend fun deleteAndUnbind(category: Category) {
        clearNotesCategory(category.id)
        delete(category)
    }

    @Query("UPDATE notes SET categoryId = NULL WHERE categoryId = :categoryId")
    suspend fun clearNotesCategory(categoryId: Long)

    @Delete
    suspend fun delete(category: Category)
}

@Dao
interface TagDao {

    @Query("SELECT * FROM tags ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<Tag>>

    @Query("SELECT * FROM tags WHERE name = :name LIMIT 1")
    suspend fun getByName(name: String): Tag?

    @Query("SELECT * FROM tags WHERE name COLLATE NOCASE = :name LIMIT 1")
    suspend fun getByNameCI(name: String): Tag?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(tag: Tag): Long

    @Update
    suspend fun update(tag: Tag)

    /** 删标签：仅解除绑定，不动笔记（FR-5 级联策略） */
    @Transaction
    suspend fun deleteAndUnbind(tag: Tag) {
        unbindAll(tag.id)
        delete(tag)
    }

    @Query("DELETE FROM note_tag_cross_ref WHERE tagId = :tagId")
    suspend fun unbindAll(tagId: Long)

    @Delete
    suspend fun delete(tag: Tag)
}

@Dao
interface CrossRefDao {

    @Query("SELECT * FROM note_tag_cross_ref")
    suspend fun getAll(): List<NoteTagCrossRef>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(refs: List<NoteTagCrossRef>)

    @Query("DELETE FROM note_tag_cross_ref WHERE noteId = :noteId")
    suspend fun clearForNote(noteId: Long)

    @Query("""
        SELECT tags.* FROM tags
        JOIN note_tag_cross_ref ON tags.id = note_tag_cross_ref.tagId
        WHERE note_tag_cross_ref.noteId = :noteId
        ORDER BY tags.name ASC
    """)
    fun observeTagsForNote(noteId: Long): Flow<List<Tag>>

    @Query("""
        SELECT tags.* FROM tags
        JOIN note_tag_cross_ref ON tags.id = note_tag_cross_ref.tagId
        WHERE note_tag_cross_ref.noteId = :noteId
        ORDER BY tags.name ASC
    """)
    suspend fun getTagsForNote(noteId: Long): List<Tag>

    // ---------- 漫游卡片批量取元数据（一次查询，避免逐卡片 N+1）----------

    @Query("""
        SELECT note_tag_cross_ref.noteId AS noteId, tags.name AS name
        FROM note_tag_cross_ref
        JOIN tags ON tags.id = note_tag_cross_ref.tagId
        WHERE note_tag_cross_ref.noteId IN (:noteIds)
        ORDER BY tags.name ASC
    """)
    suspend fun getTagNamesForNotes(noteIds: List<Long>): List<NoteTagName>
}

/** 轻量投影：笔记id + 标签名（仅用于漫游展示，不落库） */
data class NoteTagName(val noteId: Long, val name: String)

/** 轻量投影：笔记id + 分类名（仅用于漫游展示，不落库） */
data class NoteCategoryName(val noteId: Long, val name: String)

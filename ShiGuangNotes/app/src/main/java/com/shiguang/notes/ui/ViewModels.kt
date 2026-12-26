package com.shiguang.notes.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shiguang.notes.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.random.Random

/** 每条笔记最多可挂的标签数（v1.4 需求变更） */
const val MAX_TAGS_PER_NOTE = 3

/** 笔记列表页 */
class NoteListViewModel(app: Application) : AndroidViewModel(app) {

    private val db = AppDatabase.get(app)

    val searchQuery = MutableStateFlow("")
    val selectedCategoryId = MutableStateFlow<Long?>(null) // null=全部

    val notes: StateFlow<List<Note>> = combine(
        db.noteDao().observeAll(), searchQuery
    ) { list, q ->
        val trimmed = q.trim()
        if (trimmed.isEmpty()) list
        else list.filter {
            it.content.contains(trimmed, true) ||
                it.source?.contains(trimmed, true) == true ||
                it.author?.contains(trimmed, true) == true ||
                it.thought?.contains(trimmed, true) == true
        }
    }.combine(selectedCategoryId) { list, cat ->
        if (cat == null) list else list.filter { it.categoryId == cat }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories = db.categoryDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun deleteNote(id: Long) = viewModelScope.launch {
        db.crossRefDao().clearForNote(id)
        db.noteDao().deleteById(id)
    }
}

/** 编辑页（新建/编辑合一） */
class NoteEditViewModel(app: Application) : AndroidViewModel(app) {

    private val db = AppDatabase.get(app)

    val categories = db.categoryDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTags = db.tagDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _noteTags = MutableStateFlow<List<Tag>>(emptyList())
    val noteTags: StateFlow<List<Tag>> = _noteTags.asStateFlow()

    /** 当前编辑的笔记（编辑模式载入后非空） */
    private val _currentNote = MutableStateFlow<Note?>(null)
    val currentNote: StateFlow<Note?> = _currentNote.asStateFlow()

    private var editingId: Long? = null
    private var originalCreatedAt: Long = 0L

    /** 是否正在保存——防止保存落库期间用户连点「收好」导致重复插入 */
    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    fun load(noteId: Long?) {
        editingId = noteId
        viewModelScope.launch {
            if (noteId == null) {
                _noteTags.value = emptyList()
                _currentNote.value = null
            } else {
                val note = db.noteDao().getById(noteId) ?: return@launch
                originalCreatedAt = note.createdAt
                _currentNote.value = note
                _noteTags.value = db.crossRefDao().getTagsForNote(noteId)
            }
        }
    }

    fun toggleTag(tag: Tag) {
        _noteTags.value = if (_noteTags.value.any { it.id == tag.id })
            _noteTags.value - tag
        else if (_noteTags.value.size >= MAX_TAGS_PER_NOTE)
            _noteTags.value   // 已满，忽略新增（UI 层会置灰，此处兜底）
        else
            _noteTags.value + tag
    }

    /** 快捷新建标签；重名时选中已有项，满 3 个时仅创建不选中，结果经回调告知 UI */
    fun quickCreateTag(name: String, onCreated: (Tag, Boolean) -> Unit) = viewModelScope.launch {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return@launch
        val existing = db.tagDao().getByNameCI(trimmed)
        if (existing != null) {
            val selected = !_noteTags.value.any { it.id == existing.id }
            toggleTag(existing)
            onCreated(existing, selected)
        } else {
            val newId = db.tagDao().insert(Tag(name = trimmed, createdAt = System.currentTimeMillis()))
            if (newId > 0) {
                val created = Tag(id = newId, name = trimmed, createdAt = System.currentTimeMillis())
                val canSelect = _noteTags.value.size < MAX_TAGS_PER_NOTE
                if (canSelect) toggleTag(created)
                onCreated(created, canSelect)
            }
        }
    }

    /** 保存：新建记录 createdAt；编辑保持 createdAt 不变（FR-1/R1.2, R3.4） */
    fun save(
        content: String, source: String?, author: String?, thought: String?,
        categoryId: Long?, onDone: (Boolean) -> Unit
    ) {
        // 互斥：已在保存中则直接吞掉后续点击（不回调），保证一次编辑只落库一条
        if (_isSaving.compareAndSet(expect = false, update = true).not()) return
        viewModelScope.launch {
            var succeeded = false
            try {
                val trimmed = content.trim()
                if (trimmed.isEmpty()) { onDone(false); return@launch }

                val now = System.currentTimeMillis()
                val noteId: Long
                if (editingId == null) {
                    noteId = db.noteDao().insert(
                        Note(content = trimmed, source = source?.trim()?.ifEmpty { null },
                            author = author?.trim()?.ifEmpty { null },
                            thought = thought?.trim()?.ifEmpty { null },
                            categoryId = categoryId, createdAt = now, updatedAt = now)
                    )
                    // 关键：落库后立即把本次会话标记为"编辑该笔记"，
                    // 即便保存态意外失效，后续点击也只会 update，不会再 insert
                    editingId = noteId
                } else {
                    val old = db.noteDao().getById(editingId!!)!!
                    db.noteDao().update(
                        old.copy(content = trimmed, source = source?.trim()?.ifEmpty { null },
                            author = author?.trim()?.ifEmpty { null },
                            thought = thought?.trim()?.ifEmpty { null },
                            categoryId = categoryId, updatedAt = now)
                    )
                    noteId = editingId!!
                    db.crossRefDao().clearForNote(noteId)
                }
                db.crossRefDao().insertAll(_noteTags.value.map { NoteTagCrossRef(noteId, it.id) })
                succeeded = true
                onDone(true)
            } catch (e: Exception) {
                onDone(false)
            } finally {
                // 成功后不复位：UI 仍停留展示"已收好"动画（约 1.2s）才返回，
                // 此窗口必须保持按钮禁用，否则再点会因 editingId 已切换/状态复位而重复落库。
                // 仅在空内容或异常时复位，允许用户修正后重试。
                if (!succeeded) _isSaving.value = false
            }
        }
    }
}

/** 漫游页（FR-2：三种范围 + Fisher-Yates 洗牌 + 无限循环；滑动窗口保留最近 5 条） */
class RoamViewModel(app: Application) : AndroidViewModel(app) {

    private val db = AppDatabase.get(app)

    /** 漫游范围：All / ByTag(tagId) / ByCategory(categoryId) */
    sealed interface RoamScope {
        data object All : RoamScope
        data class ByTag(val tagId: Long, val name: String) : RoamScope
        data class ByCategory(val categoryId: Long?, val name: String) : RoamScope // null=未分类
    }

    /** 漫游模式（仅范围=全部时可选）：随缘=普通随机；移景=相邻笔记分类交错 */
    enum class RoamMode { SUIYUAN, YIJING }

    private val prefs = app.getSharedPreferences("roam_prefs", 0)

    /** 向前翻时保留的最近看过条数；更早的从窗口移除 */
    private val keepBehind = 5

    /** 当前页之后提前追加的余量，保证快速连翻也有内容 */
    private val AHEAD_PAGES = 5

    /** 窗口裁剪/页码校正进行中，防止 Pager 回调重入 */
    private var syncing = false

    val scope = MutableStateFlow<RoamScope>(RoamScope.All)

    /** 当前漫游模式（默认随缘，本地持久化） */
    private val _mode = MutableStateFlow(
        if (prefs.getBoolean("mode_yijing", false)) RoamMode.YIJING else RoamMode.SUIYUAN
    )
    val mode: StateFlow<RoamMode> = _mode.asStateFlow()

    /** 本次遭遇中已点过心的笔记 id（卡片与详情弹窗共享，保证互斥，只点一次） */
    private val _heartedIds = MutableStateFlow<Set<Long>>(emptySet())
    val heartedIds: StateFlow<Set<Long>> = _heartedIds.asStateFlow()

    val tags = db.tagDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val categories = db.categoryDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** 当前滑动窗口（Pager 实际渲染的笔记） */
    private val _window = MutableStateFlow<List<Note>>(emptyList())
    val window: StateFlow<List<Note>> = _window.asStateFlow()

    /** 窗口中每条笔记的标签名（noteId -> 标签名列表） */
    private val _tagMap = MutableStateFlow<Map<Long, List<String>>>(emptyMap())
    val tagMap: StateFlow<Map<Long, List<String>>> = _tagMap.asStateFlow()

    /** 窗口中每条笔记的分类名（noteId -> 分类名） */
    private val _categoryMap = MutableStateFlow<Map<Long, String>>(emptyMap())
    val categoryMap: StateFlow<Map<Long, String>> = _categoryMap.asStateFlow()

    /** 提示文案（刷新后轻提示用），取走即清空 */
    private val _hint = MutableStateFlow<String?>(null)
    val hint: StateFlow<String?> = _hint.asStateFlow()
    fun consumeHint() { _hint.value = null }

    /**
     * 洗牌纪元：每次 reshuffle 完成窗口重建后 +1。
     * UI 观察到纪元变化即把 Pager 强制重置回第 0 张——
     * 否则 PagerState 会停在洗牌前的页码（可能恰好是新窗口的最后一页，
     * 向前翻是幽灵页、向后无下一页，只能回滑一次才能继续）
     */
    private val _resetEpoch = MutableStateFlow(0L)
    val resetEpoch: StateFlow<Long> = _resetEpoch.asStateFlow()

    // 当前洗牌池（一轮内顺序固定，用完自动重开新一轮）
    private var pool: List<Note> = emptyList()
    private var poolIndex = 0
    private var lastPage = 0

    /** 洗牌代际：每次 reshuffle 启动 +1；挂起恢复后若代际已变则本次结果作废，防止快切竞态 */
    private var reshuffleGeneration = 0

    fun setScope(s: RoamScope) {
        scope.value = s
        reshuffle()
    }

    /** 切换漫游模式（持久化）并重新洗牌；移景不可行时由 reshuffle 自动降级并轻提示 */
    fun setMode(m: RoamMode) {
        _mode.value = m
        prefs.edit().putBoolean("mode_yijing", m == RoamMode.YIJING).apply()
        reshuffle()
    }

    /**
     * 点心：互斥（同一次遭遇只生效一次，卡片与详情弹窗共享状态）。
     * 返回 true 表示本次点击生效，UI 据此播放动效。
     */
    fun heart(noteId: Long, onResult: (Boolean) -> Unit) = viewModelScope.launch {
        if (noteId in _heartedIds.value) {
            onResult(false)
            return@launch
        }
        _heartedIds.value = _heartedIds.value + noteId
        db.noteDao().incrementHeart(noteId)
        onResult(true)
    }

    /** 重新洗牌（进入漫游 / 切换范围 / 点击刷新时触发），窗口重置 */
    fun reshuffle() = viewModelScope.launch {
        val gen = ++reshuffleGeneration
        val list = when (val s = scope.value) {
            RoamScope.All -> db.noteDao().getAllOnce()
            is RoamScope.ByTag -> db.noteDao().observeByTag(s.tagId).first()
            is RoamScope.ByCategory ->
                if (s.categoryId == null) db.noteDao().observeUncategorized().first()
                else db.noteDao().observeByCategory(s.categoryId).first()
        }
        // 查询期间若又触发了新一次洗牌（快切模式/范围），本次结果整体丢弃
        if (gen != reshuffleGeneration) return@launch
        // 新一轮遭遇，点心互斥状态清空（同一条笔记下次还能再点）
        _heartedIds.value = emptySet()
        pool = shufflePool(list)
        poolIndex = 0
        lastPage = 0
        syncing = false
        _window.value = emptyList()
        if (pool.isNotEmpty()) {
            // 起始必须放多页：若只有 1 页，HorizontalPager 无法翻页，
            // currentPage 不变，syncToPage 也没机会触发，会彻底「划不动」
            appendOnce(AHEAD_PAGES + 1)
            refreshMetadata()
        } else {
            _tagMap.value = emptyMap()
            _categoryMap.value = emptyMap()
        }
        // 新窗口就位后再通知 UI 把 Pager 归位到第 0 张
        _resetEpoch.value++
    }

    /**
     * 按当前模式洗牌：
     * - 随缘 / 非「全部」范围：Fisher-Yates
     * - 移景：同分类内部随机，按随机轮询每轮各分类各出 1 张，保证相邻分类不同
     * 移景不可行（只涉及 1 个分类）时自动降级随缘并给一句轻提示；
     * 排程末尾大分类无其他分类可避时放弃避邻，不断流。
     */
    private fun shufflePool(list: List<Note>, avoidFirstCategory: Long? = null): List<Note> {
        if (_mode.value != RoamMode.YIJING || scope.value !is RoamScope.All) {
            return list.shuffled()
        }
        val buckets = list.groupBy { it.categoryId }
            .values.map { it.shuffled().toMutableList() }
        if (buckets.size < 2) {
            _hint.value = "当前笔记只属于一个分类，已使用随缘模式"
            return list.shuffled()
        }
        // 随机轮询排程：每一轮把所有非空分类随机排序后各取 1 条。
        // 旧实现固定选「剩余最多的桶」，条数悬殊时（如 429 vs 290 vs 其余合计 415）
        // 前两个大桶会被连续交替几百次，小分类始终出不来。
        // 轮询保证每轮各分类都出场一次、顺序随机，既避邻又均匀；
        // 末尾小分类耗尽后，个别大分类相邻属设计允许的「放弃避邻不断流」。
        val result = ArrayList<Note>(list.size)
        var lastNote: Note? = null
        while (true) {
            val alive = buckets.filter { it.isNotEmpty() }.toMutableList()
            if (alive.isEmpty()) break
            alive.shuffle()
            // 本轮第一条不能与上轮末条同类；同时兼顾跨轮避邻约束 avoidFirstCategory
            val forbidden = lastNote?.categoryId ?: avoidFirstCategory
            val firstIdx = alive.indexOfFirst { it.first().categoryId != forbidden }
            if (firstIdx > 0) {
                val t = alive[0]; alive[0] = alive[firstIdx]; alive[firstIdx] = t
            }
            for (bucket in alive) {
                val note = bucket.removeAt(0)
                result.add(note)
                lastNote = note
            }
        }
        return result
    }

    /** 点击刷新：重新拉库洗牌，给出轻提示 */
    fun refresh() {
        _hint.value = "已换一批"
        reshuffle()
    }

    suspend fun syncToPage(page: Int, scrollPager: suspend (Int) -> Unit) {
        if (syncing) return
        if (page > lastPage) {
            // 向后：当前页接近窗口末尾（剩余不足 AHEAD_PAGES）即提前补一轮，
            // 保证快滑手势的同一帧后面已有新页，不必回滑一次才触发追加
            if (pool.isNotEmpty() && _window.value.lastIndex < page + AHEAD_PAGES) {
                appendOnce(AHEAD_PAGES)
            }
            lastPage = page
        } else if (page < lastPage) {
            val drop = (page - keepBehind).coerceAtLeast(0)
            if (drop > 0) {
                _window.value = _window.value.drop(drop)
                lastPage -= drop
                refreshMetadata()
                // 窗口头部被移除，同一笔记页码整体前移 drop，必须同步 Pager，
                // 否则 Pager 仍指向旧索引，向前翻会被弹回。
                // try/finally：若本协程在 scrollPager 挂起期间被取消（快速甩动/重组），
                // syncing 也必须复位，否则残留为 true，此后所有翻页同步被短路，彻底划不动
                syncing = true
                try {
                    scrollPager(page - drop)
                } finally {
                    syncing = false
                }
            } else {
                lastPage = page
            }
        }
    }
    /** 从池中取至多 count 条追加到窗口；池用完自动重洗开新一轮（避免紧邻重复） */
    private fun appendOnce(count: Int) {
        val added = ArrayList<Note>()
        var guard = 0
        while (added.size < count && guard < count + 4) {
            guard++
            if (poolIndex >= pool.size) {
                val tailNotes = _window.value.takeLast(2) + added
                val tail = tailNotes.map { it.id }.toHashSet()
                // 新一轮重洗（移景模式同样交错，并约束新轮首条不与上轮末同分类）
                val avoidCat = tailNotes.lastOrNull()?.categoryId
                pool = shufflePool(pool, avoidCat).let { sh ->
                    // 笔记数很少时过滤后可能为空，退而使用完整洗牌结果，避免断流
                    sh.dropWhile { it.id in tail }.ifEmpty { sh }
                }
                poolIndex = 0
            }
            if (poolIndex < pool.size) {
                added.add(pool[poolIndex])
                poolIndex++
            }
        }
        if (added.isNotEmpty()) {
            _window.value = _window.value + added
            refreshMetadata()
        }
    }


    /** 按当前窗口批量加载分类/标签名 */
    private fun refreshMetadata() = viewModelScope.launch {
        val ids = _window.value.map { it.id }
        if (ids.isEmpty()) {
            _tagMap.value = emptyMap()
            _categoryMap.value = emptyMap()
            return@launch
        }
        _tagMap.value = db.crossRefDao().getTagNamesForNotes(ids)
            .groupBy({ it.noteId }, { it.name })
        _categoryMap.value = db.noteDao().getCategoryNamesForNotes(ids)
            .associate { it.noteId to it.name }
    }
}

/** 标签分类管理页（FR-5） */
class ManageViewModel(app: Application) : AndroidViewModel(app) {

    private val db = AppDatabase.get(app)

    val categories = db.categoryDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val tags = db.tagDao().observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val noteCountByCategory = db.noteDao().observeAll()
        .map { notes -> notes.groupingBy { it.categoryId }.eachCount() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    /** 重置落花榜：清空所有花数 */
    fun resetRanking(onDone: () -> Unit) = viewModelScope.launch {
        db.noteDao().resetHearts()
        onDone()
    }

    fun addCategory(name: String, onResult: (Boolean, String?) -> Unit) = viewModelScope.launch {
        val t = name.trim()
        if (t.isEmpty()) { onResult(false, "名称不能为空"); return@launch }
        if (db.categoryDao().getByNameCI(t) != null) {
            onResult(false, "已存在同名分类"); return@launch
        }
        db.categoryDao().insert(Category(name = t, createdAt = System.currentTimeMillis()))
        onResult(true, null)
    }

    fun renameCategory(id: Long, newName: String, onResult: (Boolean, String?) -> Unit) = viewModelScope.launch {
        val t = newName.trim()
        if (t.isEmpty()) { onResult(false, "名称不能为空"); return@launch }
        val c = db.categoryDao().getById(id) ?: return@launch
        val dup = db.categoryDao().getByNameCI(t)
        if (dup != null && dup.id != id) { onResult(false, "已存在同名分类"); return@launch }
        db.categoryDao().update(c.copy(name = t))
        onResult(true, null)
    }

    fun deleteCategory(c: Category) = viewModelScope.launch {
        db.categoryDao().deleteAndUnbind(c)   // 级联：笔记归未分类
    }

    fun addTag(name: String, onResult: (Boolean, String?) -> Unit) = viewModelScope.launch {
        val t = name.trim()
        if (t.isEmpty()) { onResult(false, "名称不能为空"); return@launch }
        if (db.tagDao().getByNameCI(t) != null) {
            onResult(false, "已存在同名标签"); return@launch
        }
        db.tagDao().insert(Tag(name = t, createdAt = System.currentTimeMillis()))
        onResult(true, null)
    }

    fun renameTag(id: Long, newName: String, onResult: (Boolean, String?) -> Unit) = viewModelScope.launch {
        val t = newName.trim()
        if (t.isEmpty()) { onResult(false, "名称不能为空"); return@launch }
        val target = db.tagDao().observeAll().first().find { it.id == id } ?: return@launch
        val dup = db.tagDao().getByNameCI(t)
        if (dup != null && dup.id != id) { onResult(false, "已存在同名标签"); return@launch }
        db.tagDao().update(target.copy(name = t))
        onResult(true, null)
    }

    fun deleteTag(t: Tag) = viewModelScope.launch {
        db.tagDao().deleteAndUnbind(t)        // 级联：仅解绑
    }
}

/** 落花榜：花数降序（同数按保存时间更早的在前），无花不榜 */
class RankingViewModel(app: Application) : AndroidViewModel(app) {

    private val db = AppDatabase.get(app)

    val ranking: StateFlow<List<Note>> = db.noteDao().observeRanking()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** 单条笔记实时数据（弹窗期间花数变化即时刷新） */
    fun observeNote(id: Long): Flow<Note?> =
        db.noteDao().observeAll().map { list -> list.find { it.id == id } }

    fun observeCategoryName(id: Long): Flow<String?> = flow {
        emit(db.noteDao().getCategoryNamesForNotes(listOf(id)).firstOrNull()?.name)
    }

    fun observeTagNames(id: Long): Flow<List<String>> = flow {
        emit(db.crossRefDao().getTagNamesForNotes(listOf(id)).map { it.name })
    }
}

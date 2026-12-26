package com.shiguang.notes.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** 笔记表：保存日期=createdAt，编辑不可改 */
@Entity(tableName = "notes")
data class Note(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val content: String,                 // 正文（必填）
    val source: String? = null,          // 出处
    val author: String? = null,          // 作者
    val thought: String? = null,         // 想法
    val categoryId: Long? = null,        // 归属分类（NULL=未分类）
    val hearts: Int = 0,                 // 心数（漫游中每点一次 +1，只增不减）
    val createdAt: Long,                 // 首次保存时间戳（毫秒），不可改
    val updatedAt: Long                  // 最后编辑时间戳
)

@Entity(tableName = "categories")
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,                    // 分类名（唯一，用户自建，单层）
    val createdAt: Long
)

@Entity(tableName = "tags")
data class Tag(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,                    // 标签名（唯一）
    val createdAt: Long
)

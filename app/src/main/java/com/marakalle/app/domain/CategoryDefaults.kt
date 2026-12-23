package com.marakalle.app.domain

object CategoryDefaults {
    const val HEALTH_ID = "health"
    const val STUDY_ID = "study"
    const val WORK_ID = "work"
    const val PERSONAL_ID = "personal"
    const val SHOPPING_ID = "shopping"
    const val FAMILY_ID = "family"
    const val FINANCE_ID = "finance"
    const val OTHER_ID = "other"

    val list: List<Category> = listOf(
        Category(HEALTH_ID, "Health", "health", 0xFF07B596, 0),
        Category(STUDY_ID, "Study", "study", 0xFF2854D8, 1),
        Category(WORK_ID, "Work", "work", 0xFFEE5626, 2),
        Category(PERSONAL_ID, "Personal", "personal", 0xFFF6C324, 3),
        Category(SHOPPING_ID, "Shopping", "shopping", 0xFFE64E6B, 4),
        Category(FAMILY_ID, "Family", "family", 0xFFFF8C42, 5),
        Category(FINANCE_ID, "Finance", "finance", 0xFF2A9D8F, 6),
        Category(OTHER_ID, "Other", "tag", 0xFF7A7385, 7),
    )

    fun byId(id: String?): Category =
        list.firstOrNull { it.id == id } ?: list.last()
}

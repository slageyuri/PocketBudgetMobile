package com.example.pocketbudget.data

import androidx.compose.ui.graphics.Color

// fixed list of categories (same idea as ItemCategory in the Shopping List homework)
// the enum name is also the id that Gemini has to answer with
enum class Category(val label: String, val emoji: String, val color: Color) {
    GROCERIES("Groceries", "🛒", Color(0xFF2E7D32)),
    EATING_OUT("Eating out", "🍽️", Color(0xFFE65100)),
    TRANSPORT("Transport", "🚌", Color(0xFF1565C0)),
    FUN("Fun", "🎉", Color(0xFF8E24AA)),
    SHOPPING("Shopping", "🛍️", Color(0xFFC2185B)),
    BILLS("Bills", "💡", Color(0xFF5D4037)),
    HEALTH("Health", "💊", Color(0xFF00838F)),
    OTHER("Other", "📦", Color(0xFF546E7A));
}

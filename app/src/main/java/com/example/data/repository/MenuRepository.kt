package com.example.data.repository

import com.example.data.local.MenuItemDao
import com.example.data.model.MenuItem
import kotlinx.coroutines.flow.Flow

class MenuRepository(private val menuItemDao: MenuItemDao) {

    val allMenuItems: Flow<List<MenuItem>> = menuItemDao.getAllMenuItems()

    suspend fun getMenuItemByDate(date: String): MenuItem? {
        return menuItemDao.getMenuItemByDate(date)
    }

    suspend fun getCount(): Int {
        return menuItemDao.getCount()
    }

    fun searchMenuItems(query: String): Flow<List<MenuItem>> {
        return menuItemDao.searchMenuItems("%$query%")
    }

    suspend fun insertAll(items: List<MenuItem>) {
        menuItemDao.insertAll(items)
    }

    suspend fun clearAll() {
        menuItemDao.deleteAll()
    }
}

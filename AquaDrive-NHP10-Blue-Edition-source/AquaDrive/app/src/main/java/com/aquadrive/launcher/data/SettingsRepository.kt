package com.aquadrive.launcher.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SettingsRepository(private val dao: SettingsDao) {

    val settings: Flow<SettingsEntity> = dao.observe().map { it ?: SettingsEntity() }

    suspend fun current(): SettingsEntity = dao.get() ?: SettingsEntity()

    suspend fun update(transform: (SettingsEntity) -> SettingsEntity) {
        dao.upsert(transform(current()).copy(id = 1))
    }
}

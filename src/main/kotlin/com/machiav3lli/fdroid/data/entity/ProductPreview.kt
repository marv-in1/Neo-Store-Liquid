package com.machiav3lli.fdroid.data.entity

import com.machiav3lli.fdroid.data.database.entity.Repository

data class ProductPreview(
    val packageName: String,
    val name: String = "",
    val summary: String = "",
    val description: String = "",
    val developer: String = "",
    val version: String = "",
    val icon: String = "",
    val metadataIcon: String = "",
    val repository: Repository? = null,
    val isLoading: Boolean = false,
)

package com.machiav3lli.fdroid.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.machiav3lli.fdroid.data.entity.ProductPreview
import com.machiav3lli.fdroid.data.repository.ProductsRepository
import com.machiav3lli.fdroid.data.repository.RepositoriesRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ProductPreviewVM(
    private val productsRepo: ProductsRepository,
    private val reposRepo: RepositoriesRepository,
) : ViewModel() {
    private val _preview = MutableStateFlow<ProductPreview?>(null)
    val preview: StateFlow<ProductPreview?> = _preview.asStateFlow()

    private var loadJob: Job? = null

    fun show(packageName: String) {
        if (packageName.isBlank()) {
            dismiss()
            return
        }

        loadJob?.cancel()
        _preview.value = ProductPreview(
            packageName = packageName,
            isLoading = true,
        )
        loadJob = viewModelScope.launch {
            val products = productsRepo.loadProduct(packageName)
            val repositories = reposRepo.getAll().first()
            val embeddedProduct = products.maxByOrNull { it.product.updated }
                ?: products.firstOrNull()

            _preview.value = embeddedProduct?.let { embedded ->
                val product = embedded.product
                ProductPreview(
                    packageName = product.packageName,
                    name = product.label,
                    summary = product.summary,
                    description = product.description,
                    developer = product.author.name,
                    version = embedded.version,
                    icon = product.icon,
                    metadataIcon = product.metadataIcon,
                    repository = repositories.firstOrNull { it.id == product.repositoryId },
                )
            } ?: ProductPreview(packageName = packageName)
        }
    }

    fun dismiss() {
        loadJob?.cancel()
        loadJob = null
        _preview.value = null
    }
}

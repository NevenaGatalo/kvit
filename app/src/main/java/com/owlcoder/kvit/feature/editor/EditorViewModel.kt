package com.owlcoder.kvit.feature.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import com.owlcoder.kvit.data.BillingCycle
import com.owlcoder.kvit.data.Categories
import com.owlcoder.kvit.data.SubStatus
import com.owlcoder.kvit.data.Subscription
import com.owlcoder.kvit.data.SubscriptionRepository
import java.time.LocalDate

data class EditorForm(
    val id: Long = 0,
    val name: String = "",
    val amountText: String = "",
    val currency: String = "EUR",
    val cycle: BillingCycle = BillingCycle.MONTHLY,
    val anchorDate: LocalDate = LocalDate.now(),
    /** Stable category key (see [Categories.KEYS]); UI localizes the label. */
    val category: String = Categories.OTHER,
    val notes: String = "",
    val remindDaysBefore: Int = 3,
    val notify: Boolean = true,
    val status: SubStatus = SubStatus.ACTIVE,
) {
    val amountCents: Long? get() = amountText.replace(',', '.').toDoubleOrNull()?.let { (it * 100).toLong() }
    val isValid: Boolean get() = name.isNotBlank() && (amountCents ?: 0) > 0
}

class EditorViewModel(private val repo: SubscriptionRepository) : ViewModel() {

    suspend fun load(id: Long): EditorForm? {
        val s = repo.get(id) ?: return null
        return EditorForm(
            id = s.id,
            name = s.name,
            amountText = s.amount.toString(),
            currency = s.currency,
            cycle = s.cycle,
            anchorDate = s.anchorDate,
            category = Categories.normalize(s.category),
            notes = s.notes.orEmpty(),
            remindDaysBefore = s.remindDaysBefore,
            notify = s.notify,
            status = s.status,
        )
    }

    fun save(form: EditorForm, onDone: () -> Unit) {
        val cents = form.amountCents ?: return
        viewModelScope.launch {
            repo.save(
                Subscription(
                    id = form.id,
                    name = form.name.trim(),
                    iconKey = null,
                    amountCents = cents,
                    currency = form.currency,
                    cycle = form.cycle,
                    anchorDate = form.anchorDate,
                    category = Categories.normalize(form.category),
                    status = form.status,
                    notes = form.notes.ifBlank { null },
                    remindDaysBefore = form.remindDaysBefore,
                    notify = form.notify,
                ),
            )
            onDone()
        }
    }

    fun delete(id: Long, onDone: () -> Unit) {
        viewModelScope.launch {
            repo.get(id)?.let { repo.delete(it) }
            onDone()
        }
    }
}

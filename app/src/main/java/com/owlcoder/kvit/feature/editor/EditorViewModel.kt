package com.owlcoder.kvit.feature.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import com.owlcoder.kvit.data.BillingCycle
import com.owlcoder.kvit.data.Categories
import com.owlcoder.kvit.data.SubStatus
import com.owlcoder.kvit.data.Subscription
import com.owlcoder.kvit.data.SubscriptionRepository
import java.math.BigDecimal
import java.math.RoundingMode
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
    /**
     * Typed amount in cents, or null when it isn't a usable number. Scaled in
     * decimal, because 19.99 * 100 as a Double is 1998.99... and would lose a cent.
     */
    val amountCents: Long?
        get() = amountText.replace(',', '.').toDoubleOrNull()
            ?.takeIf { it.isFinite() }
            ?.let { BigDecimal.valueOf(it).movePointRight(2).setScale(0, RoundingMode.HALF_UP).toBigInteger() }
            ?.takeIf { it.bitLength() < Long.SIZE_BITS }
            ?.toLong()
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

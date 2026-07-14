package com.owlcoder.kvit.data

import androidx.room.TypeConverter
import java.time.LocalDate

class Converters {
    @TypeConverter fun dateToEpoch(d: LocalDate?): Long? = d?.toEpochDay()
    @TypeConverter fun epochToDate(v: Long?): LocalDate? = v?.let(LocalDate::ofEpochDay)

    @TypeConverter fun cycleToName(c: BillingCycle): String = c.name
    @TypeConverter fun nameToCycle(v: String): BillingCycle = BillingCycle.valueOf(v)

    @TypeConverter fun statusToName(s: SubStatus): String = s.name
    @TypeConverter fun nameToStatus(v: String): SubStatus = SubStatus.valueOf(v)
}

package com.christmaskiwi.data.repository

import com.christmaskiwi.data.db.PhotoEntity
import java.time.LocalDate

/** Uses the same stable, date-based photo choice on Home and in the widget. */
fun selectPhotoOfTheDay(
    photos: List<PhotoEntity>,
    date: LocalDate = LocalDate.now()
): PhotoEntity? {
    if (photos.isEmpty()) return null
    val index = (date.dayOfYear - 1) % photos.size
    return photos[index]
}

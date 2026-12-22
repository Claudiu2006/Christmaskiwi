package com.christmaskiwi.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** A four-choice question used by the offline trivia game. */
@Entity(
    tableName = "trivia_questions",
    indices = [Index(value = ["relatedPhotoId"])],
    foreignKeys = [
        ForeignKey(
            entity = PhotoEntity::class,
            parentColumns = ["id"],
            childColumns = ["relatedPhotoId"],
            onDelete = ForeignKey.SET_NULL
        )
    ]
)
data class TriviaQuestionEntity(
    @PrimaryKey
    val id: String,

    val question: String,

    /** JSON array of exactly four answer strings, e.g. [\"A\",\"B\",\"C\",\"D\"]. */
    val optionsJson: String,

    /** Zero-based answer position: 0, 1, 2, or 3. */
    val correctIndex: Int,

    /** Optional clue photo. Deleting that photo keeps the question and sets this to null. */
    val relatedPhotoId: String? = null,

    val explanation: String = ""
)

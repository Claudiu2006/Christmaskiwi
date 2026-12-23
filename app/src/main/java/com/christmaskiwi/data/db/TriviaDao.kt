package com.christmaskiwi.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TriviaDao {
    @Query("SELECT * FROM trivia_questions ORDER BY id ASC")
    fun observeAll(): Flow<List<TriviaQuestionEntity>>

    @Query("SELECT * FROM trivia_questions ORDER BY id ASC")
    suspend fun getAll(): List<TriviaQuestionEntity>

    @Query("SELECT * FROM trivia_questions ORDER BY RANDOM() LIMIT 1")
    suspend fun getRandom(): TriviaQuestionEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(question: TriviaQuestionEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(questions: List<TriviaQuestionEntity>)

    @Query("DELETE FROM trivia_questions")
    suspend fun deleteAll()

    @Query("DELETE FROM trivia_questions WHERE id = :id")
    suspend fun deleteById(id: String)
}

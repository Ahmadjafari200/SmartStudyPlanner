package com.example.smartstudyplanner

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface StudyPlannerDao {
    // پروفایل‌ها
    @Query("SELECT * FROM student_profiles ORDER BY id ASC")
    fun observeProfiles(): Flow<List<StudentProfile>>

    @Query("SELECT * FROM student_profiles ORDER BY id ASC")
    suspend fun getProfilesOnce(): List<StudentProfile>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: StudentProfile): Long

    @Update
    suspend fun updateProfile(profile: StudentProfile)

    @Delete
    suspend fun deleteProfile(profile: StudentProfile)

    // دروس روزانه هر پروفایل
    @Query("SELECT * FROM daily_subject_plans WHERE profileId = :profileId")
    fun observeSubjectPlans(profileId: Long): Flow<List<DailySubjectPlan>>

    @Query("SELECT * FROM daily_subject_plans WHERE profileId = :profileId")
    suspend fun getSubjectPlansOnce(profileId: Long): List<DailySubjectPlan>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubjectPlan(plan: DailySubjectPlan)

    @Query("DELETE FROM daily_subject_plans WHERE profileId = :profileId")
    suspend fun clearSubjectPlansForProfile(profileId: Long)

    // کلاس‌های فوق‌برنامه هر پروفایل
    @Query("SELECT * FROM extra_classes WHERE profileId = :profileId ORDER BY id ASC")
    fun observeExtraClasses(profileId: Long): Flow<List<ExtraClassEntity>>

    @Query("SELECT * FROM extra_classes WHERE profileId = :profileId ORDER BY id ASC")
    suspend fun getExtraClassesOnce(profileId: Long): List<ExtraClassEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExtraClass(extra: ExtraClassEntity): Long

    @Delete
    suspend fun deleteExtraClass(extra: ExtraClassEntity)

    // سوابق پیشرفت هر پروفایل
    @Query("SELECT * FROM progress_snapshots WHERE profileId = :profileId ORDER BY dateStr ASC")
    fun observeProgressSnapshots(profileId: Long): Flow<List<ProgressSnapshotEntity>>

    @Query("SELECT * FROM progress_snapshots WHERE profileId = :profileId ORDER BY dateStr ASC")
    suspend fun getProgressSnapshotsOnce(profileId: Long): List<ProgressSnapshotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProgressSnapshot(snapshot: ProgressSnapshotEntity)

    @Query("DELETE FROM progress_snapshots WHERE profileId = :profileId AND dateStr = :dateStr")
    suspend fun deleteSnapshotForDate(profileId: Long, dateStr: String)

    // --- تکالیف روزانه ---
    @Query("SELECT * FROM homeworks WHERE profileId = :profileId ORDER BY isDone ASC, priority DESC, id DESC")
    fun observeHomeworks(profileId: Long): Flow<List<HomeworkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHomework(homework: HomeworkEntity)

    @Update
    suspend fun updateHomework(homework: HomeworkEntity)

    @Delete
    suspend fun deleteHomework(homework: HomeworkEntity)

    // --- سختی، تسلط و هدف مطالعاتی دروس ---
    @Query("SELECT * FROM subject_meta WHERE profileId = :profileId ORDER BY subjectName ASC")
    fun observeSubjectMetas(profileId: Long): Flow<List<SubjectMetaEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubjectMeta(meta: SubjectMetaEntity)

    @Delete
    suspend fun deleteSubjectMeta(meta: SubjectMetaEntity)

    // --- ثبت جلسات و زمان واقعی مطالعه ---
    @Query("SELECT * FROM study_sessions WHERE profileId = :profileId ORDER BY id DESC")
    fun observeStudySessions(profileId: Long): Flow<List<StudySessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudySession(session: StudySessionEntity)

    @Delete
    suspend fun deleteStudySession(session: StudySessionEntity)

    // --- امتحانات و شمارش معکوس ---
    @Query("SELECT * FROM exams WHERE profileId = :profileId ORDER BY examDateMillis ASC")
    fun observeExams(profileId: Long): Flow<List<ExamEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExam(exam: ExamEntity)

    @Delete
    suspend fun deleteExam(exam: ExamEntity)

    // --- مرور فاصله‌دار (SRS) ---
    @Query("SELECT * FROM spaced_reviews WHERE profileId = :profileId ORDER BY nextReviewMillis ASC")
    fun observeSpacedReviews(profileId: Long): Flow<List<SpacedReviewEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSpacedReview(review: SpacedReviewEntity)

    @Update
    suspend fun updateSpacedReview(review: SpacedReviewEntity)

    @Delete
    suspend fun deleteSpacedReview(review: SpacedReviewEntity)
}

@Database(
    entities = [
        StudentProfile::class,
        DailySubjectPlan::class,
        ExtraClassEntity::class,
        ProgressSnapshotEntity::class,
        HomeworkEntity::class,
        SubjectMetaEntity::class,
        StudySessionEntity::class,
        ExamEntity::class,
        SpacedReviewEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): StudyPlannerDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "smart_study_planner_secure.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
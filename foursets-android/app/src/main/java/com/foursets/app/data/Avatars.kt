package com.foursets.app.data

import androidx.annotation.DrawableRes
import com.foursets.app.R
import kotlin.random.Random

/**
 * The twelve illustrated profile pictures. A profile stores only the [id]; the
 * artwork lives in res/drawable-nodpi (cut by tools/make-avatars.py).
 */
enum class Avatar(val id: String, val sex: Sex, @DrawableRes val drawable: Int) {
    Male01("male_01", Sex.Male, R.drawable.avatar_male_01),
    Male02("male_02", Sex.Male, R.drawable.avatar_male_02),
    Male03("male_03", Sex.Male, R.drawable.avatar_male_03),
    Male04("male_04", Sex.Male, R.drawable.avatar_male_04),
    Male05("male_05", Sex.Male, R.drawable.avatar_male_05),
    Male06("male_06", Sex.Male, R.drawable.avatar_male_06),
    Male07("male_07", Sex.Male, R.drawable.avatar_male_07),
    Male08("male_08", Sex.Male, R.drawable.avatar_male_08),
    Female01("female_01", Sex.Female, R.drawable.avatar_female_01),
    Female02("female_02", Sex.Female, R.drawable.avatar_female_02),
    Female03("female_03", Sex.Female, R.drawable.avatar_female_03),
    Female04("female_04", Sex.Female, R.drawable.avatar_female_04);

    companion object {
        /** The avatar a stored id names, or null for a missing or unknown id (shown as the placeholder). */
        fun of(id: String?): Avatar? = entries.firstOrNull { it.id == id }

        /** The avatars that match [sex]; everyone when no sex is given. */
        fun choices(sex: Sex?): List<Avatar> = if (sex == null) entries else entries.filter { it.sex == sex }

        /**
         * The avatar a profile should keep. One that is already assigned never changes, so
         * repeating setup, restarting or signing in again keeps the same picture. Otherwise one
         * is drawn at random from the avatars for [sex]; with no sex, none is assumed and the
         * person can pick their own.
         */
        fun assign(current: String?, sex: Sex?, random: Random = Random.Default): String? =
            of(current)?.id ?: sex?.let { choices(it).random(random).id }
    }
}

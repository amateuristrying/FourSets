package com.foursets.app.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.foursets.app.data.Format
import com.foursets.app.data.MealEntry
import com.foursets.app.data.PersonalStore
import com.foursets.app.ui.AnimatedNumber
import com.foursets.app.ui.Brand
import com.foursets.app.ui.BrandSheet
import com.foursets.app.ui.BrandStepper
import com.foursets.app.ui.BrandTextField
import com.foursets.app.ui.DateChip
import com.foursets.app.ui.DateTimeRow
import com.foursets.app.ui.Dates
import com.foursets.app.ui.GhostButton
import com.foursets.app.ui.JournalCard
import com.foursets.app.ui.JournalEmpty
import com.foursets.app.ui.MetricValue
import com.foursets.app.ui.Motion
import com.foursets.app.ui.SectionHeading
import com.foursets.app.ui.SectionPage
import com.foursets.app.ui.SmallLabel
import com.foursets.app.ui.StoreError
import com.foursets.app.ui.pressable
import com.foursets.app.ui.reveal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun NutritionScreen(store: PersonalStore) {
    var day by rememberSaveable { mutableStateOf(Dates.today()) }
    var adding by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<MealEntry?>(null) }

    SectionPage {
        SectionHeading("Nutrition", "Fuel your day", "A little more awareness. One meal at a time.")
        DateChip(day, { day = it }, modifier = Modifier.reveal(2))
        AnimatedContent(day, transitionSpec = { Motion.fadeThrough() }, label = "nutritionDay") { current ->
            val meals = store.meals.filter { it.localDate == current }
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                JournalCard(Modifier.reveal(3)) {
                    SmallLabel("What you’ve logged")
                    Spacer(Modifier.height(18.dp))
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AnimatedNumber("${meals.sumOf { it.calories }.roundToInt()}", TextStyle(fontSize = 52.sp, fontWeight = FontWeight.SemiBold))
                        Text("kcal", fontSize = 15.sp, color = Brand.secondary, modifier = Modifier.padding(bottom = 10.dp))
                    }
                    Spacer(Modifier.height(18.dp))
                    Row {
                        MetricValue("${meals.size}", "meals", Modifier.weight(1f))
                        MetricValue("${meals.mapNotNull { it.protein }.sum().roundToInt()} g", "protein recorded", Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(18.dp))
                    Text("Estimates from your entries, not a daily target. Unlogged food isn’t included.", fontSize = 12.sp, color = Brand.secondary)
                }
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Brand.ink)
                        .pressable(label = "Add a meal") { adding = true }.padding(20.dp).reveal(4),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Outlined.AddAPhoto, null, tint = Brand.onInk, modifier = Modifier.size(26.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("What’s on your plate?", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Brand.onInk)
                        Text("Add a photo or describe your meal", fontSize = 12.sp, color = Brand.onInk)
                    }
                    Icon(Icons.Outlined.Add, null, tint = Brand.onInk)
                }
                SmallLabel("Your meals", Modifier.reveal(5))
                if (meals.isEmpty()) {
                    JournalEmpty(Icons.Outlined.Restaurant, "Start with what you ate.",
                        "Add the dish, its portion and any extras. Review the estimate before it goes into your journal.", Modifier.reveal(5))
                }
                meals.forEachIndexed { index, meal ->
                    JournalCard(Modifier.reveal(5 + index).pressable { editing = meal }) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            val photo = remember(meal.photo) { meal.photo?.let(::decodePhoto) }
                            if (photo != null) {
                                Image(photo, null, contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(width = 58.dp, height = 64.dp).clip(RoundedCornerShape(12.dp)))
                            } else {
                                Icon(Icons.Outlined.Restaurant, null, tint = Brand.ink, modifier = Modifier.width(42.dp))
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(meal.name, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Brand.ink)
                                Text("${meal.calories.roundToInt()} kcal · ${Format.number(meal.servings, 2)} serving(s)", fontSize = 12.sp, color = Brand.secondary)
                                Text(Dates.time(meal.date), fontSize = 11.sp, color = Brand.secondary)
                            }
                        }
                    }
                }
            }
        }
        StoreError(store.error)
    }

    if (adding) MealEditor(store, existing = null, initialDate = day) { adding = false }
    editing?.let { MealEditor(store, existing = it, initialDate = it.localDate) { editing = null } }
}

/** Add or edit a meal: photo, details, review. Each block rises in as the sheet opens. */
@Composable
fun MealEditor(store: PersonalStore, existing: MealEntry?, initialDate: LocalDate, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var date by remember {
        mutableLongStateOf(existing?.date ?: if (initialDate == Dates.today()) System.currentTimeMillis()
        else Dates.millis(LocalDateTime.of(initialDate, LocalTime.NOON)))
    }
    var notes by remember { mutableStateOf(existing?.notes.orEmpty()) }
    var servings by remember { mutableDoubleStateOf(existing?.servings ?: 1.0) }
    var calories by remember { mutableStateOf(existing?.caloriesPerServing?.let { Format.number(it, 1) }.orEmpty()) }
    var protein by remember { mutableStateOf(existing?.proteinPerServing?.let { Format.number(it, 1) }.orEmpty()) }
    var photo by remember { mutableStateOf(existing?.photo) }
    var portion by remember { mutableStateOf(existing?.portion.orEmpty()) }
    var preparation by remember { mutableStateOf(existing?.preparation.orEmpty()) }
    var loadingPhoto by remember { mutableStateOf(false) }
    var issue by remember { mutableStateOf<String?>(null) }
    var deleting by remember { mutableStateOf(false) }

    val kcal = calories.replace(',', '.').trim().toDoubleOrNull()
    val proteinValue = protein.replace(',', '.').trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
    val valid = name.isNotBlank() && kcal != null && kcal in 0.0..10000.0 &&
        (protein.isBlank() || (proteinValue != null && proteinValue in 0.0..1000.0))

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        loadingPhoto = true; issue = null
        scope.launch {
            val prepared = withContext(Dispatchers.IO) { runCatching { preparePhoto(context, uri) }.getOrNull() }
            if (prepared == null) issue = "This photo couldn’t be loaded. Try another image or continue with text."
            else photo = prepared
            loadingPhoto = false
        }
    }

    BrandSheet(
        title = if (existing == null) "Add a meal" else "Edit meal",
        onDismiss = onDismiss,
        confirmLabel = "Save",
        confirmEnabled = valid && !loadingPhoto,
        cancelLabel = "Cancel",
        onConfirm = {
            val meal = MealEntry(
                id = existing?.id ?: java.util.UUID.randomUUID().toString(), date = date, name = name.trim(), notes = notes,
                servings = servings, caloriesPerServing = kcal ?: 0.0, proteinPerServing = proteinValue, photo = photo,
                portion = portion, preparation = preparation,
            )
            if (store.save(meal)) onDismiss()
        },
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SmallLabel("01 · Your meal", Modifier.reveal(0).padding(top = 8.dp))
            val bitmap = remember(photo) { photo?.let(::decodePhoto) }
            AnimatedVisibility(bitmap != null, enter = fadeIn(tween(320)) + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    bitmap?.let {
                        Image(it, null, contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(210.dp).clip(RoundedCornerShape(16.dp)))
                    }
                    GhostButton("Remove photo", color = androidx.compose.ui.graphics.Color(0xFFFF5A4E)) { photo = null }
                }
            }
            Row(
                Modifier.reveal(1).heightIn(min = 44.dp).pressable(enabled = !loadingPhoto) {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Outlined.Image, null, tint = Brand.ink)
                Text(if (photo == null) "Choose a food photo" else "Change photo", fontSize = 15.sp, color = Brand.ink)
                AnimatedVisibility(loadingPhoto) { CircularProgressIndicator(Modifier.size(16.dp), color = Brand.ink, strokeWidth = 2.dp) }
            }
            BrandTextField(name, { name = it }, "What did you eat?", Modifier.reveal(2), singleLine = false)
            Box(Modifier.reveal(2)) { DateTimeRow("When", date, { date = it }, allowFuture = false) }
            Text("Photos stay on your device and are saved without location or camera details.", fontSize = 12.sp, color = Brand.secondary)

            SmallLabel("02 · A few details", Modifier.reveal(3).padding(top = 8.dp))
            BrandTextField(portion, { portion = it }, "One serving? e.g. 1 bowl, 250 g", Modifier.reveal(3), singleLine = false)
            BrandTextField(preparation, { preparation = it }, "Preparation, sauces or oil?", Modifier.reveal(3), singleLine = false)
            Box(Modifier.reveal(4)) {
                BrandStepper("Servings eaten", (servings * 4).roundToInt(), 1..80, display = { Format.number(it / 4.0, 2) }) {
                    servings = it / 4.0
                }
            }
            Row(Modifier.reveal(4), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.AutoAwesome, null, tint = Brand.secondary, modifier = Modifier.size(16.dp))
                Text("On-device meal estimates aren’t available on Android yet. Enter values from a label or your own estimate.",
                    fontSize = 12.sp, color = Brand.secondary)
            }

            SmallLabel("03 · Review your estimate", Modifier.reveal(5).padding(top = 8.dp))
            NumberField("Calories", calories, { calories = it }, "kcal / serving", Modifier.reveal(5))
            NumberField("Protein", protein, { protein = it }, "g / serving (optional)", Modifier.reveal(5))
            Row(Modifier.reveal(6)) {
                Text("Total eaten", fontSize = 15.sp, color = Brand.ink, modifier = Modifier.weight(1f))
                AnimatedNumber(kcal?.let { "${(it * servings).roundToInt()} kcal" } ?: "—", TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold))
            }
            BrandTextField(notes, { notes = it }, "Notes", Modifier.reveal(6), singleLine = false)
            Text("Values are per serving. Check portions or use the label before saving.", fontSize = 12.sp, color = Brand.secondary)
            StoreError(issue ?: store.error)
            if (existing != null) {
                GhostButton("Delete meal", color = androidx.compose.ui.graphics.Color(0xFFFF5A4E)) { deleting = true }
            }
        }
    }

    if (deleting && existing != null) {
        AlertDialog(
            onDismissRequest = { deleting = false },
            title = { Text("Delete this meal?") },
            confirmButton = { TextButton({ deleting = false; if (store.removeMeal(existing.id)) onDismiss() }) { Text("Delete meal") } },
            dismissButton = { TextButton({ deleting = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun NumberField(label: String, value: String, onChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, fontSize = 15.sp, color = Brand.ink, modifier = Modifier.width(80.dp))
        BrandTextField(value, onChange, placeholder, Modifier.weight(1f), keyboardType = KeyboardType.Decimal)
    }
}

fun decodePhoto(base64: String): ImageBitmap? = runCatching {
    val bytes = Base64.decode(base64, Base64.DEFAULT)
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
}.getOrNull()

/**
 * Downsample to at most 1024 px, apply orientation and re-encode as JPEG. Re-encoding
 * drops EXIF (location, camera); photos never leave the device.
 */
private fun preparePhoto(context: Context, uri: Uri): String {
    val bitmap: Bitmap = if (Build.VERSION.SDK_INT >= 28) {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
            val longest = max(info.size.width, info.size.height)
            if (longest > 1024) {
                val scale = 1024f / longest
                decoder.setTargetSize((info.size.width * scale).roundToInt(), (info.size.height * scale).roundToInt())
            }
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
    } else {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 1024) sample *= 2
        val decoded = context.contentResolver.openInputStream(uri).use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: error("decode failed")
        val longest = max(decoded.width, decoded.height)
        if (longest > 1024) {
            val scale = 1024f / longest
            Bitmap.createScaledBitmap(decoded, (decoded.width * scale).roundToInt(), (decoded.height * scale).roundToInt(), true)
        } else decoded
    }
    val output = ByteArrayOutputStream()
    bitmap.compress(Bitmap.CompressFormat.JPEG, 78, output)
    return Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
}

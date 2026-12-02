package com.wesee.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.wesee.app.R
import com.wesee.app.network.ApiResult
import com.wesee.app.network.AtlasApi
import com.wesee.app.settings.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * Fotos de perfil: a fonte da verdade é o BACKEND (a foto acompanha a conta); aqui fica só um cache em disco para abrir rápido e
 * funcionar sem internet, e o estado do Compose que mantém Perfil e Homes sincronizados (trocar a foto no Perfil atualiza
 * a Home na hora, sem reiniciar). Chaves: [OWN] = foto do usuário logado; [pcdKey] = foto de um PCD vinculado.
 *
 * Revalidação por ETag: abrir uma tela custa uma requisição curta (304 quando a foto não mudou). O cache é apagado no logout
 * ([clearAll]); ao entrar de novo a foto volta do servidor.
 */
object ProfilePhotos {
    const val OWN = "own"
    fun pcdKey(pcdId: Long) = "pcd:$pcdId"

    private const val PREFS = "wesee_photos"
    /** Lado maior da foto enviada: suficiente para o avatar e bem leve (dezenas de KB). */
    private const val UPLOAD_MAX_SIDE = 512
    private const val DISPLAY_MAX_SIDE = 1024

    /** Sem foto = chave ausente. Estado do Compose: ler em um composable faz a tela recompor quando mudar. */
    private val bitmaps = mutableStateMapOf<String, ImageBitmap>()

    fun bitmap(key: String): ImageBitmap? = bitmaps[key]

    private fun file(ctx: Context, key: String) =
        File(File(ctx.filesDir, "photos").apply { mkdirs() }, key.replace(':', '_') + ".jpg")

    private fun prefs(ctx: Context) =
        ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private suspend fun setBitmap(key: String, bmp: ImageBitmap) = withContext(Dispatchers.Main.immediate) {
        bitmaps[key] = bmp
    }

    private suspend fun removeBitmap(key: String) = withContext(Dispatchers.Main.immediate) {
        bitmaps.remove(key)
    }

    private suspend fun hasBitmap(key: String): Boolean = withContext(Dispatchers.Main.immediate) {
        bitmaps.containsKey(key)
    }

    /**
     * Mostra o que há em disco (rápido) e depois revalida no servidor. Para [OWN], [ownerEmail] impede que a foto de uma conta
     * apareça em outra (ex.: sessão expirada e login com outro usuário sem passar pelo logout).
     */
    suspend fun refresh(ctx: Context, key: String, token: String?, ownerEmail: String? = null) =
        withContext(Dispatchers.IO) {
            val prefs = prefs(ctx)
            if (key == OWN && ownerEmail != null && prefs.getString("owner_own", null) != ownerEmail) {
                clearKey(ctx, key)
                prefs.edit().putString("owner_own", ownerEmail).apply()
            }
            val cached = file(ctx, key)
            if (cached.exists() && !hasBitmap(key)) {
                decode(cached)?.let { setBitmap(key, it) }
            }
            if (token == null) return@withContext
            val path = if (key == OWN) "/user/me/photo" else "/api/responsavel/pcds/${key.removePrefix("pcd:")}/foto"
            val etag = if (cached.exists()) prefs.getString("etag_$key", null) else null
            when (val r = AtlasApi.fetchPhoto(token, path, etag)) {
                is AtlasApi.PhotoFetch.Fresh -> store(ctx, key, r.bytes, r.etag)
                is AtlasApi.PhotoFetch.NotModified -> Unit
                is AtlasApi.PhotoFetch.None -> clearKey(ctx, key)
                is AtlasApi.PhotoFetch.Failed -> if (r.error.code == 403) clearKey(ctx, key) else Unit
            }
        }

    /** Reduz a foto escolhida, envia ao servidor e, só se o envio der certo, passa a exibi-la (Perfil e Homes). */
    suspend fun uploadOwn(ctx: Context, token: String, ownerEmail: String, uri: Uri): ApiResult<Unit> =
        withContext(Dispatchers.IO) {
            val jpeg = encodeForUpload(ctx, uri)
                ?: return@withContext ApiResult.Error(-3, tr(R.string.photo_read_failed))
            when (val r = AtlasApi.uploadPhoto(token, jpeg)) {
                is ApiResult.Success -> {
                    prefs(ctx).edit().putString("owner_own", ownerEmail).apply()
                    store(ctx, OWN, jpeg, r.value.trim().ifBlank { null })
                    ApiResult.Success(Unit)
                }
                is ApiResult.Error -> r
            }
        }

    /** Logout: apaga fotos em disco, versões e estado. A foto continua no servidor, para o próximo login. */
    fun clearAll(ctx: Context) {
        File(ctx.filesDir, "photos").deleteRecursively()
        prefs(ctx).edit().clear().apply()
        if (Looper.myLooper() == Looper.getMainLooper()) {
            bitmaps.clear()
        } else {
            Handler(Looper.getMainLooper()).post { bitmaps.clear() }
        }
    }

    private suspend fun store(ctx: Context, key: String, bytes: ByteArray, etag: String?) {
        val f = file(ctx, key)
        f.writeBytes(bytes)
        val cleanEtag = etag?.trim()?.ifBlank { null }
        prefs(ctx).edit().apply {
            if (cleanEtag != null) putString("etag_$key", cleanEtag) else remove("etag_$key")
        }.apply()
        val bmp = decode(f)
        if (bmp != null) {
            setBitmap(key, bmp)
        } else {
            f.delete()
            removeBitmap(key)
        }
    }

    private suspend fun clearKey(ctx: Context, key: String) {
        file(ctx, key).delete()
        prefs(ctx).edit().remove("etag_$key").apply()
        removeBitmap(key)
    }

    private fun decode(f: File): ImageBitmap? = try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            null
        } else {
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= DISPLAY_MAX_SIDE) sample *= 2
            BitmapFactory.decodeFile(
                f.path,
                BitmapFactory.Options().apply { inSampleSize = sample }
            )?.asImageBitmap()
        }
    } catch (_: Throwable) {
        null
    }

    /**
     * Copia a Uri escolhida uma única vez para arquivo temporário, decodifica com rotação EXIF corrigida
     * (suportando HEIC/WebP/PNG/JPEG), reduz para [UPLOAD_MAX_SIDE] e gera JPEG. null = não deu para ler.
     */
    private fun encodeForUpload(ctx: Context, uri: Uri): ByteArray? {
        var tempFile: File? = null
        try {
            tempFile = File.createTempFile("wesee_upload_", ".img", ctx.cacheDir)
            val copied = ctx.contentResolver.openInputStream(uri)?.use { input ->
                tempFile.outputStream().use { output -> input.copyTo(output) }
            } ?: return null
            if (copied <= 0L) return null

            val oriented = decodeOrientedForUpload(tempFile) ?: return null
            val flat = Bitmap.createBitmap(oriented.width, oriented.height, Bitmap.Config.ARGB_8888)
            try {
                // JPEG não tem transparência: PNG com fundo transparente vai sobre branco (em vez de ficar preto)
                Canvas(flat).apply {
                    drawColor(AndroidColor.WHITE)
                    drawBitmap(oriented, 0f, 0f, null)
                }
                if (!oriented.isRecycled) oriented.recycle()

                var quality = 85
                var bytes: ByteArray
                do {
                    val out = ByteArrayOutputStream()
                    flat.compress(Bitmap.CompressFormat.JPEG, quality, out)
                    bytes = out.toByteArray()
                    quality -= 15
                } while (bytes.size > 900_000 && quality >= 40)
                return bytes
            } finally {
                if (!oriented.isRecycled) oriented.recycle()
                if (!flat.isRecycled) flat.recycle()
            }
        } catch (_: Throwable) {
            return null
        } finally {
            tempFile?.delete()
        }
    }

    private fun decodeOrientedForUpload(file: File): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                val source = ImageDecoder.createSource(file)
                return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val longest = maxOf(info.size.width, info.size.height)
                    if (longest > UPLOAD_MAX_SIDE && info.size.width > 0 && info.size.height > 0) {
                        val scale = UPLOAD_MAX_SIDE.toFloat() / longest
                        val targetW = (info.size.width * scale).toInt().coerceAtLeast(1)
                        val targetH = (info.size.height * scale).toInt().coerceAtLeast(1)
                        decoder.setTargetSize(targetW, targetH)
                    }
                }
            } catch (_: Throwable) {
                // Cai para o BitmapFactory caso o ImageDecoder falhe em algum formato específico
            }
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= UPLOAD_MAX_SIDE) sample *= 2

        val decoded = BitmapFactory.decodeFile(
            file.path,
            BitmapFactory.Options().apply { inSampleSize = sample }
        ) ?: return null

        val orientation = try {
            ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } catch (_: Throwable) {
            ExifInterface.ORIENTATION_NORMAL
        }

        val m = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> m.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> m.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> m.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> m.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> m.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                m.postRotate(90f)
                m.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                m.postRotate(270f)
                m.postScale(-1f, 1f)
            }
        }

        val longest = maxOf(decoded.width, decoded.height)
        if (longest > UPLOAD_MAX_SIDE) {
            val s = UPLOAD_MAX_SIDE.toFloat() / longest
            m.postScale(s, s)
        }

        val oriented = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, m, true)
        if (oriented !== decoded && !decoded.isRecycled) {
            decoded.recycle()
        }
        return oriented
    }
}

/** Carrega (disco → servidor) e devolve a foto do usuário logado. Perfil, Home do PCD e Home do Responsável usam a MESMA fonte. */
@Composable
fun rememberOwnPhoto(userStore: UserStore): ImageBitmap? {
    val context = LocalContext.current
    val token = userStore.token
    val email = userStore.email
    LaunchedEffect(token, email) {
        ProfilePhotos.refresh(context, ProfilePhotos.OWN, token, email)
    }
    return ProfilePhotos.bitmap(ProfilePhotos.OWN)
}

/** Preenche o círculo do avatar com a foto (recorte central, sem distorcer). O círculo/clip é de quem chama. */
@Composable
fun PhotoFill(photo: ImageBitmap, description: String?, modifier: Modifier = Modifier) {
    Image(photo, description, modifier, contentScale = ContentScale.Crop)
}

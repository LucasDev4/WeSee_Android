package com.wesee.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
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

    private fun file(ctx: Context, key: String) = File(File(ctx.filesDir, "photos").apply { mkdirs() }, key.replace(':', '_') + ".jpg")
    private fun prefs(ctx: Context) = ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /**
     * Mostra o que há em disco (rápido) e depois revalida no servidor. Para [OWN], [ownerEmail] impede que a foto de uma conta
     * apareça em outra (ex.: sessão expirada e login com outro usuário sem passar pelo logout).
     */
    suspend fun refresh(ctx: Context, key: String, token: String?, ownerEmail: String? = null) = withContext(Dispatchers.IO) {
        val prefs = prefs(ctx)
        if (key == OWN && ownerEmail != null && prefs.getString("owner_own", null) != ownerEmail) {
            clearKey(ctx, key)
            prefs.edit().putString("owner_own", ownerEmail).apply()
        }
        val cached = file(ctx, key)
        if (cached.exists() && bitmaps[key] == null) decode(cached)?.let { bitmaps[key] = it }
        if (token == null) return@withContext
        val path = if (key == OWN) "/user/me/photo" else "/api/responsavel/pcds/${key.removePrefix("pcd:")}/foto"
        val etag = if (cached.exists()) prefs.getString("etag_$key", null) else null
        when (val r = AtlasApi.fetchPhoto(token, path, etag)) {
            is AtlasApi.PhotoFetch.Fresh -> store(ctx, key, r.bytes, r.etag)
            is AtlasApi.PhotoFetch.NotModified -> Unit
            is AtlasApi.PhotoFetch.None -> clearKey(ctx, key)
            is AtlasApi.PhotoFetch.Failed -> if (r.error.code == 403) clearKey(ctx, key) else Unit   // 403 = vínculo removido: não mantém a foto
        }
    }

    /** Reduz a foto escolhida, envia ao servidor e, só se o envio der certo, passa a exibi-la (Perfil e Homes). */
    suspend fun uploadOwn(ctx: Context, token: String, ownerEmail: String, uri: Uri): ApiResult<Unit> = withContext(Dispatchers.IO) {
        val jpeg = encodeForUpload(ctx, uri) ?: return@withContext ApiResult.Error(-3, tr(R.string.photo_read_failed))
        when (val r = AtlasApi.uploadPhoto(token, jpeg)) {
            is ApiResult.Success -> {
                prefs(ctx).edit().putString("owner_own", ownerEmail).apply()
                store(ctx, OWN, jpeg, r.value.ifBlank { null })
                ApiResult.Success(Unit)
            }
            is ApiResult.Error -> r
        }
    }

    /** Logout: apaga fotos em disco, versões e estado. A foto continua no servidor, para o próximo login. */
    fun clearAll(ctx: Context) {
        File(ctx.filesDir, "photos").deleteRecursively()
        prefs(ctx).edit().clear().apply()
        bitmaps.clear()
    }

    private fun store(ctx: Context, key: String, bytes: ByteArray, etag: String?) {
        val f = file(ctx, key)
        f.writeBytes(bytes)
        prefs(ctx).edit().apply { if (etag != null) putString("etag_$key", etag) else remove("etag_$key") }.apply()
        val bmp = decode(f)
        if (bmp != null) bitmaps[key] = bmp else { f.delete(); bitmaps.remove(key) }
    }

    private fun clearKey(ctx: Context, key: String) {
        file(ctx, key).delete()
        prefs(ctx).edit().remove("etag_$key").apply()
        bitmaps.remove(key)
    }

    private fun decode(f: File): ImageBitmap? = try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.path, bounds)
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= DISPLAY_MAX_SIDE) sample *= 2
        BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
    } catch (e: Exception) {
        null
    }

    /** Lê a imagem escolhida, corrige a rotação (EXIF), reduz para [UPLOAD_MAX_SIDE] e gera JPEG. null = não deu para ler. */
    private fun encodeForUpload(ctx: Context, uri: Uri): ByteArray? {
        try {
            val resolver = ctx.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= UPLOAD_MAX_SIDE) sample *= 2
            val decoded = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            } ?: return null
            val rawOrientation: Int? = try {
                resolver.openInputStream(uri)?.use { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL) }
            } catch (e: Exception) {
                null
            }
            val orientation = rawOrientation ?: ExifInterface.ORIENTATION_NORMAL

            val m = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> m.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> m.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> m.postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> m.postScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> m.postScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> { m.postRotate(90f); m.postScale(-1f, 1f) }
                ExifInterface.ORIENTATION_TRANSVERSE -> { m.postRotate(270f); m.postScale(-1f, 1f) }
            }
            val longest = maxOf(decoded.width, decoded.height)
            if (longest > UPLOAD_MAX_SIDE) { val s = UPLOAD_MAX_SIDE.toFloat() / longest; m.postScale(s, s) }
            val oriented = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, m, true)

            // JPEG não tem transparência: PNG com fundo transparente vai sobre branco (em vez de ficar preto)
            val flat = Bitmap.createBitmap(oriented.width, oriented.height, Bitmap.Config.ARGB_8888)
            Canvas(flat).apply { drawColor(AndroidColor.WHITE); drawBitmap(oriented, 0f, 0f, null) }

            var quality = 85
            var bytes: ByteArray
            do {
                val out = ByteArrayOutputStream()
                flat.compress(Bitmap.CompressFormat.JPEG, quality, out)
                bytes = out.toByteArray()
                quality -= 15
            } while (bytes.size > 900_000 && quality >= 40)
            return bytes
        } catch (e: Exception) {
            return null
        }
    }
}

/** Carrega (disco → servidor) e devolve a foto do usuário logado. Perfil, Home do PCD e Home do Responsável usam a MESMA fonte. */
@Composable
fun rememberOwnPhoto(userStore: UserStore): ImageBitmap? {
    val context = LocalContext.current
    val token = userStore.token
    LaunchedEffect(token) { ProfilePhotos.refresh(context, ProfilePhotos.OWN, token, userStore.email) }
    return ProfilePhotos.bitmap(ProfilePhotos.OWN)
}

/** Preenche o círculo do avatar com a foto (recorte central, sem distorcer). O círculo/clip é de quem chama. */
@Composable
fun PhotoFill(photo: ImageBitmap, description: String?, modifier: Modifier = Modifier) {
    Image(photo, description, modifier, contentScale = ContentScale.Crop)
}

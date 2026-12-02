package com.wesee.app.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wesee.app.R
import com.wesee.app.ui.theme.HostGrotesk
import com.wesee.app.ui.theme.ThemedImage
import com.wesee.app.ui.theme.WeSeeInk
import com.wesee.app.ui.theme.WeSeeMid
import com.wesee.app.ui.theme.WeSeeSurface
import com.wesee.app.ui.theme.themed
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.wesee.app.ui.theme.feedbackClickable

/** Campo claro com ícone à esquerda; com [isPassword] ganha o botão de mostrar/ocultar senha. */
@Composable
fun WeSeeTextField(
    @DrawableRes icon: Int,
    placeholder: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    isPassword: Boolean = false,
) {
    var visible by remember { mutableStateOf(false) }
    val textStyle = TextStyle(color = WeSeeInk, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFamily = HostGrotesk)
    Row(
        modifier.fillMaxWidth().height(40.dp).clip(RoundedCornerShape(10.dp)).background(WeSeeSurface)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ThemedImage(painterResource(icon), null, Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        BasicTextField(
            value = value, onValueChange = onValueChange, singleLine = true,
            textStyle = textStyle, cursorBrush = SolidColor(WeSeeInk),
            keyboardOptions = KeyboardOptions(keyboardType = if (isPassword) KeyboardType.Password else keyboardType),
            visualTransformation = if (isPassword && !visible) PasswordVisualTransformation() else VisualTransformation.None,
            // o rótulo do campo ("Digite seu email aqui...") fica no próprio campo, mesmo depois de preenchido; o placeholder visual não é lido de novo
            modifier = Modifier.weight(1f).semantics { contentDescription = placeholder },
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) androidx.compose.foundation.text.BasicText(placeholder, Modifier.clearAndSetSemantics { }, style = textStyle.copy(color = themed(WeSeeInk, WeSeeMid)))
                    inner()
                }
            },
        )
        if (isPassword) {
            // botão real (papel + rótulo) com área de toque de 40 dp; o ícone em si é decorativo
            val toggleLabel = stringResource(if (visible) R.string.hide_password else R.string.show_password)
            Box(Modifier.size(40.dp).feedbackClickable(pressedScale = 0.9f) { visible = !visible }.semantics { contentDescription = toggleLabel }, contentAlignment = Alignment.Center) {
                ThemedImage(painterResource(if (visible) R.drawable.ic_visibility else R.drawable.ic_visibility_off), null, Modifier.size(20.dp))
            }
        }
    }
}

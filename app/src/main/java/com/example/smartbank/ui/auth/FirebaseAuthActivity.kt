package com.example.smartbank.ui.auth

import android.app.Activity
import android.content.Intent
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Patterns
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.example.smartbank.data.BankDb
import com.example.smartbank.data.Session
import com.example.smartbank.ui.dashboard.DashboardActivity
import com.example.smartbank.notifications.SmartBankNotifications
import kotlinx.coroutines.delay
import java.util.Locale
import java.util.concurrent.TimeUnit

private val BgDark = Color(0xFF0B0F17)
private val CardDark = Color(0xFF141B29)
private val BorderDark = Color(0xFF283246)
private val AccentGold = Color(0xFFD4AF37)
private val TextMuted = Color(0xFF9AA4B2)
private val ErrorSoft = Color(0xFFFF6B6B)
private val SuccessSoft = Color(0xFF34D399)

private const val OTP_LIFETIME_SECONDS = 300

data class BankAuthUiState(
    val isSignUpMode: Boolean = false,
    val email: String = "",
    val emailError: String? = null,
    val isEmailVerificationSent: Boolean = false,
    val isEmailVerified: Boolean = false,
    val pendingUnverifiedEmail: String? = null,
    val phone: String = "",
    val phoneError: String? = null,
    val otpCode: String = "",
    val otpError: String? = null,
    val verificationId: String? = null,
    val otpSentAtMillis: Long? = null,
    val isSendingOtp: Boolean = false,
    val isVerifyingOtp: Boolean = false,
    val isPhoneVerified: Boolean = false,
    val password: String = "",
    val passwordError: String? = null,
    val isPasswordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val statusMessage: String? = null,
    val isStatusPositive: Boolean = false,
    val isSuccess: Boolean = false,
    val signedInEmail: String = "",
    val signedInPhone: String = "",
    val signedInPassword: String = ""
)

private fun validatePassword(password: String): String? {
    if (password.length < 8) return "Password must be at least 8 characters."
    if (!password.any { it.isUpperCase() }) return "Include at least one uppercase letter."
    if (!password.any { it.isDigit() }) return "Include at least one digit."
    return null
}

private fun normalizeAndValidatePhone(rawPhone: String): Pair<String?, String?> {
    val cleaned = rawPhone.trim()
    val digits = cleaned.filter { it.isDigit() }
    if (digits.length < 10) {
        return null to "Enter a valid phone number with country code (e.g. +201001234567)."
    }
    return "+$digits" to null
}

class FirebaseAuthActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        SmartBankNotifications.createChannel(this)
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 7001)
        }
        val signedInEmail = FirebaseAuth.getInstance().currentUser?.email?.trim()?.lowercase(Locale.ROOT)
        if (signedInEmail != null && Session.current(this) == signedInEmail && BankDb.get(this).getUser(signedInEmail) != null) {
            val localUser = BankDb.get(this).getUser(signedInEmail)!!
            startActivity(Intent(this, DashboardActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
            finish()
            return
        }
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = BgDark
                ) {
                    FirebaseBankAuthScreen()
                }
            }
        }
    }
}

@Composable
fun FirebaseBankAuthScreen() {
    val context = LocalContext.current
    val activity = context as? Activity
    val auth = remember { FirebaseAuth.getInstance() }
    var uiState by remember { mutableStateOf(BankAuthUiState()) }
    var secondsLeft by remember { mutableIntStateOf(0) }
    val scrollState = rememberScrollState()

    LaunchedEffect(uiState.otpSentAtMillis, uiState.isPhoneVerified) {
        val sentAt = uiState.otpSentAtMillis
        if (sentAt == null || uiState.isPhoneVerified) {
            secondsLeft = 0
            return@LaunchedEffect
        }
        while (true) {
            val elapsedSec = ((System.currentTimeMillis() - sentAt) / 1000L).toInt()
            val rem = (OTP_LIFETIME_SECONDS - elapsedSec).coerceAtLeast(0)
            secondsLeft = rem
            if (rem == 0) {
                uiState = uiState.copy(
                    verificationId = null,
                    otpSentAtMillis = null,
                    otpCode = "",
                    otpError = null,
                    statusMessage = "5 minutes expired — tap Resend OTP or keep the entered phone.",
                    isStatusPositive = false
                )
                break
            }
            delay(1000L)
        }
    }

    fun switchMode(signUp: Boolean, keepStatusMessage: String? = null, isPositive: Boolean = false) {
        uiState = BankAuthUiState(
            isSignUpMode = signUp,
            statusMessage = keepStatusMessage,
            isStatusPositive = isPositive
        )
    }

    fun sendFirebasePhoneOtp(formattedPhone: String) {
        if (activity == null) {
            uiState = uiState.copy(phoneError = "Unable to attach to current screen.", isSendingOtp = false)
            return
        }

        uiState = uiState.copy(
            isSendingOtp = true,
            phoneError = null,
            otpError = null,
            statusMessage = null
        )

        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                uiState = uiState.copy(
                    isSendingOtp = false,
                    isVerifyingOtp = false,
                    isPhoneVerified = true,
                    otpCode = credential.smsCode ?: uiState.otpCode,
                    statusMessage = "Phone verified automatically by Firebase.",
                    isStatusPositive = true
                )
            }

            override fun onVerificationFailed(e: FirebaseException) {
                // يقبل أي رقم كمدخل في العرض حتى لو Firebase رفض إرسال SMS لعدم تفعيل الإنتاج/التست
                uiState = uiState.copy(
                    isSendingOtp = false,
                    isVerifyingOtp = false,
                    isPhoneVerified = false,
                    statusMessage = "SMS blocked by Firebase (${e.localizedMessage ?: "region/billing"}). Phone is still accepted as input; verify email to log in.",
                    isStatusPositive = false
                )
            }

            override fun onCodeSent(verId: String, token: PhoneAuthProvider.ForceResendingToken) {
                uiState = uiState.copy(
                    isSendingOtp = false,
                    verificationId = verId,
                    otpSentAtMillis = System.currentTimeMillis(),
                    statusMessage = "Firebase sent OTP to $formattedPhone (valid for 5:00).",
                    isStatusPositive = true
                )
            }
        }

        val options = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber(formattedPhone)
            .setTimeout(120L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)
            .build()

        PhoneAuthProvider.verifyPhoneNumber(options)
    }

    fun verifyFirebaseOtpCode() {
        val verId = uiState.verificationId
        val code = uiState.otpCode.trim()
        if (verId.isNullOrBlank() || secondsLeft <= 0) {
            uiState = uiState.copy(otpError = "OTP expired or not sent. Tap Send/Resend OTP.")
            return
        }
        if (code.length < 6) {
            uiState = uiState.copy(otpError = "Enter the 6-digit code from Firebase.")
            return
        }

        uiState = uiState.copy(isVerifyingOtp = true, otpError = null, statusMessage = null)
        val credential = PhoneAuthProvider.getCredential(verId, code)
        val currentUser = auth.currentUser

        val onVerified = {
            uiState = uiState.copy(
                isVerifyingOtp = false,
                isPhoneVerified = true,
                statusMessage = "Phone OTP verified.",
                isStatusPositive = true
            )
        }

        if (currentUser != null) {
            currentUser.updatePhoneNumber(credential)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        onVerified()
                    } else {
                        uiState = uiState.copy(
                            isVerifyingOtp = false,
                            otpError = task.exception?.localizedMessage ?: "Invalid OTP code."
                        )
                    }
                }
        } else {
            auth.signInWithCredential(credential)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        auth.signOut()
                        onVerified()
                    } else {
                        uiState = uiState.copy(
                            isVerifyingOtp = false,
                            otpError = task.exception?.localizedMessage ?: "Invalid OTP code."
                        )
                    }
                }
        }
    }

    fun resendVerificationEmailNow() {
        val trimmedEmail = (uiState.pendingUnverifiedEmail ?: uiState.email).trim()
        val pass = uiState.password
        if (trimmedEmail.isBlank() || pass.isBlank()) {
            uiState = uiState.copy(
                statusMessage = "Enter email and password first to resend verification email.",
                isStatusPositive = false
            )
            return
        }
        uiState = uiState.copy(isLoading = true, statusMessage = null)
        auth.signInWithEmailAndPassword(trimmedEmail, pass)
            .addOnCompleteListener { task ->
                val user = auth.currentUser
                if (task.isSuccessful && user != null) {
                    user.sendEmailVerification().addOnCompleteListener { mailTask ->
                        auth.signOut()
                        uiState = uiState.copy(
                            isLoading = false,
                            isEmailVerificationSent = mailTask.isSuccessful,
                            statusMessage = if (mailTask.isSuccessful) {
                                "Verification email resent to $trimmedEmail. Approve it, then Log In."
                            } else {
                                mailTask.exception?.localizedMessage ?: "Failed to resend email."
                            },
                            isStatusPositive = mailTask.isSuccessful
                        )
                    }
                } else {
                    uiState = uiState.copy(
                        isLoading = false,
                        statusMessage = task.exception?.localizedMessage ?: "Could not resend verification email.",
                        isStatusPositive = false
                    )
                }
            }
    }

    if (uiState.isSuccess) {
        LaunchedEffect(uiState.isSuccess) {
            val signedEmail = uiState.signedInEmail.trim().lowercase(Locale.ROOT)
            val localName = signedEmail.substringBefore("@").replace('.', ' ').replace('_', ' ')
                .split(' ').filter { it.isNotBlank() }.joinToString(" ") { it.replaceFirstChar { ch -> ch.uppercase() } }
                .ifBlank { "Smart Bank Customer" }
            val localError = BankDb.get(context).syncFirebaseUser(
                name = localName,
                email = signedEmail,
                phone = uiState.signedInPhone,
                password = uiState.signedInPassword
            )
            if (localError != null) {
                uiState = uiState.copy(isSuccess = false, isLoading = false, statusMessage = localError, isStatusPositive = false)
                return@LaunchedEffect
            }
            Session.start(context, signedEmail, true)
            context.startActivity(
                Intent(context, DashboardActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            )
            (context as? Activity)?.finish()
        }
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = AccentGold)
        }
        return
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedBorderColor = AccentGold,
        unfocusedBorderColor = BorderDark,
        focusedLabelColor = AccentGold,
        unfocusedLabelColor = TextMuted,
        cursorColor = AccentGold,
        errorBorderColor = ErrorSoft,
        errorLabelColor = ErrorSoft,
        errorSupportingTextColor = ErrorSoft
    )

    val timerText = String.format(Locale.US, "%02d:%02d", secondsLeft / 60, secondsLeft % 60)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = CardDark),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(AccentGold.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountBalance,
                            contentDescription = "Bank Graphic",
                            tint = AccentGold,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (uiState.isSignUpMode) "CREATE VAULT ACCOUNT" else "VAULT BANK",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = AccentGold,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = "Email verification required before Log In + Any phone input.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilterChip(
                    selected = !uiState.isSignUpMode,
                    onClick = { switchMode(signUp = false) },
                    label = { Text("Log In") },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = CardDark,
                        labelColor = TextMuted,
                        selectedContainerColor = AccentGold,
                        selectedLabelColor = BgDark
                    ),
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = uiState.isSignUpMode,
                    onClick = { switchMode(signUp = true) },
                    label = { Text("Sign Up") },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = CardDark,
                        labelColor = TextMuted,
                        selectedContainerColor = AccentGold,
                        selectedLabelColor = BgDark
                    ),
                    modifier = Modifier.weight(1f)
                )
            }

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = CardDark),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = uiState.email,
                        onValueChange = {
                            uiState = uiState.copy(
                                email = it,
                                emailError = null,
                                isEmailVerified = false,
                                isEmailVerificationSent = false,
                                pendingUnverifiedEmail = null,
                                statusMessage = null
                            )
                        },
                        label = { Text("Email Address") },
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = AccentGold) },
                        trailingIcon = {
                            if (uiState.isEmailVerified) {
                                Icon(Icons.Default.CheckCircle, contentDescription = "Verified", tint = SuccessSoft)
                            }
                        },
                        isError = uiState.emailError != null,
                        supportingText = { uiState.emailError?.let { Text(it) } },
                        singleLine = true,
                        colors = fieldColors,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = uiState.phone,
                        onValueChange = {
                            uiState = uiState.copy(
                                phone = it,
                                phoneError = null,
                                otpError = null,
                                verificationId = null,
                                otpSentAtMillis = null,
                                isPhoneVerified = false,
                                statusMessage = null
                            )
                        },
                        label = { Text("Phone Number (any e.g. +201001234567)") },
                        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = AccentGold) },
                        trailingIcon = {
                            if (uiState.isPhoneVerified) {
                                Icon(Icons.Default.CheckCircle, contentDescription = "Phone Verified", tint = SuccessSoft)
                            }
                        },
                        isError = uiState.phoneError != null,
                        supportingText = { uiState.phoneError?.let { Text(it) } },
                        singleLine = true,
                        colors = fieldColors,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when {
                                uiState.isPhoneVerified -> "Phone OTP verified"
                                uiState.verificationId != null && secondsLeft > 0 -> "Firebase OTP active ($timerText)"
                                else -> "Optional: test Firebase OTP (any phone saved on Sign Up)"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (uiState.isPhoneVerified) SuccessSoft else TextMuted,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            enabled = !uiState.isSendingOtp && !uiState.isPhoneVerified,
                            onClick = {
                                val (normalized, err) = normalizeAndValidatePhone(uiState.phone)
                                if (err != null || normalized == null) {
                                    uiState = uiState.copy(phoneError = err, isPhoneVerified = false)
                                } else {
                                    sendFirebasePhoneOtp(normalized)
                                }
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentGold)
                        ) {
                            if (uiState.isSendingOtp) {
                                CircularProgressIndicator(strokeWidth = 2.dp, color = AccentGold, modifier = Modifier.size(16.dp))
                            } else {
                                Text(
                                    text = when {
                                        uiState.isPhoneVerified -> "Verified"
                                        uiState.verificationId != null -> "Resend OTP"
                                        else -> "Send OTP"
                                    },
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    if (uiState.verificationId != null && !uiState.isPhoneVerified) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            OutlinedTextField(
                                value = uiState.otpCode,
                                onValueChange = {
                                    uiState = uiState.copy(
                                        otpCode = it.filter { ch -> ch.isDigit() }.take(6),
                                        otpError = null,
                                        statusMessage = null
                                    )
                                },
                                label = { Text("6-Digit Firebase OTP") },
                                leadingIcon = { Icon(Icons.Default.Sms, contentDescription = null, tint = AccentGold) },
                                isError = uiState.otpError != null,
                                supportingText = { uiState.otpError?.let { Text(it) } },
                                singleLine = true,
                                colors = fieldColors,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                enabled = !uiState.isVerifyingOtp,
                                onClick = { verifyFirebaseOtpCode() },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AccentGold, contentColor = BgDark),
                                modifier = Modifier.padding(top = 8.dp)
                            ) {
                                if (uiState.isVerifyingOtp) {
                                    CircularProgressIndicator(strokeWidth = 2.dp, color = BgDark, modifier = Modifier.size(18.dp))
                                } else {
                                    Text("Verify", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = uiState.password,
                        onValueChange = {
                            uiState = uiState.copy(password = it, passwordError = null, statusMessage = null)
                        },
                        label = { Text("Password") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = AccentGold) },
                        trailingIcon = {
                            IconButton(onClick = { uiState = uiState.copy(isPasswordVisible = !uiState.isPasswordVisible) }) {
                                Icon(
                                    imageVector = if (uiState.isPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (uiState.isPasswordVisible) "Hide password" else "Show password",
                                    tint = TextMuted
                                )
                            }
                        },
                        isError = uiState.passwordError != null,
                        supportingText = { uiState.passwordError?.let { Text(it) } },
                        singleLine = true,
                        colors = fieldColors,
                        visualTransformation = if (uiState.isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        enabled = !uiState.isLoading,
                        onClick = {
                            val trimmedEmail = uiState.email.trim()
                            val emailValid = Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()
                            val (normalizedPhone, phoneErr) = normalizeAndValidatePhone(uiState.phone)
                            val passErr = validatePassword(uiState.password)

                            if (!emailValid) {
                                uiState = uiState.copy(emailError = "Enter a valid email address.")
                                return@Button
                            }
                            if (phoneErr != null || normalizedPhone == null) {
                                uiState = uiState.copy(phoneError = phoneErr)
                                return@Button
                            }
                            if (passErr != null) {
                                uiState = uiState.copy(passwordError = passErr)
                                return@Button
                            }

                            uiState = uiState.copy(isLoading = true, statusMessage = null)

                            if (uiState.isSignUpMode) {
                                auth.createUserWithEmailAndPassword(trimmedEmail, uiState.password)
                                    .addOnCompleteListener { task ->
                                        val createdUser = auth.currentUser
                                        if (task.isSuccessful && createdUser != null) {
                                            createdUser.sendEmailVerification().addOnCompleteListener { mailTask ->
                                                auth.signOut()
                                                switchMode(
                                                    signUp = false,
                                                    keepStatusMessage = if (mailTask.isSuccessful) "Account created. Verification email sent — approve it before Log In." else (mailTask.exception?.localizedMessage ?: "Account created, but verification email could not be sent."),
                                                    isPositive = mailTask.isSuccessful
                                                )
                                            }
                                        } else {
                                            uiState = uiState.copy(
                                                isLoading = false,
                                                statusMessage = task.exception?.localizedMessage ?: "Sign up failed.",
                                                isStatusPositive = false
                                            )
                                        }
                                    }
                            } else {
                                auth.signInWithEmailAndPassword(trimmedEmail, uiState.password)
                                    .addOnCompleteListener { task ->
                                        val user = auth.currentUser
                                        if (!task.isSuccessful || user == null) {
                                            uiState = uiState.copy(
                                                isLoading = false,
                                                statusMessage = task.exception?.localizedMessage ?: "Log in failed.",
                                                isStatusPositive = false
                                            )
                                            return@addOnCompleteListener
                                        }
                                        user.reload().addOnCompleteListener { reloadTask ->
                                            val freshUser = auth.currentUser
                                            val verified = reloadTask.isSuccessful && freshUser?.isEmailVerified == true
                                            if (!verified || freshUser == null) {
                                                auth.signOut()
                                                uiState = uiState.copy(
                                                    isLoading = false,
                                                    isEmailVerified = false,
                                                    pendingUnverifiedEmail = trimmedEmail,
                                                    statusMessage = "Email not verified yet. Open your inbox, approve the verification link, then Log In again.",
                                                    isStatusPositive = false
                                                )
                                                return@addOnCompleteListener
                                            }
                                            uiState = uiState.copy(
                                                isLoading = false,
                                                isEmailVerified = true,
                                                pendingUnverifiedEmail = null,
                                                isSuccess = true,
                                                signedInEmail = freshUser.email ?: trimmedEmail,
                                                signedInPhone = normalizedPhone,
                                                signedInPassword = uiState.password,
                                                email = "",
                                                phone = "",
                                                password = "",
                                                otpCode = ""
                                            )
                                        }
                                    }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentGold, contentColor = BgDark),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        if (uiState.isLoading) {
                            CircularProgressIndicator(strokeWidth = 2.dp, color = BgDark, modifier = Modifier.size(22.dp))
                        } else {
                            Text(
                                text = if (uiState.isSignUpMode) "Sign Up" else "Log In",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (!uiState.isSignUpMode && uiState.pendingUnverifiedEmail != null) {
                        OutlinedButton(
                            enabled = !uiState.isLoading,
                            onClick = { resendVerificationEmailNow() },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentGold),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Resend Verification Email")
                        }
                    }

                    uiState.statusMessage?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (uiState.isStatusPositive) SuccessSoft else ErrorSoft
                        )
                    }
                }
            }
        }
    }
}


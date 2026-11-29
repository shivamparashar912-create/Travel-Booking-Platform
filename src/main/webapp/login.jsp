<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.Travel.config.AppConfig" %>
<%@ page import="com.Travel.util.HtmlEscapeUtil" %>
<%
    String errorMsg = (String) request.getAttribute("errorMessage");
    String googleClientId = AppConfig.getGoogleClientId();
    if (googleClientId == null) {
        googleClientId = "";
    }
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Login &amp; Sign Up - Travel Platform</title>
    <link rel="stylesheet" href="css/style.css">
    <script src="https://accounts.google.com/gsi/client" async defer></script>
</head>
<body class="auth-page">
    <div class="auth-container">
        <h2 class="auth-title">TravelPlatform</h2>

        <!-- Error Message Display -->
        <div id="authErrorMsg" class="error-msg<%= errorMsg != null ? " is-visible" : "" %>">
            <%= errorMsg != null ? HtmlEscapeUtil.escapeHtml(errorMsg) : "" %>
        </div>

        <!-- Login / Signup Tabs -->
        <div class="tab-container">
            <div class="tab active" onclick="switchTab('login')">LOGIN</div>
            <div class="tab" onclick="switchTab('signup')">SIGN UP</div>
        </div>

        <!-- LOGIN FORM -->
        <div id="login-form" class="form-section active">
            <form action="LoginServlet" method="post" id="loginFormElement" novalidate>
                <input type="hidden" name="action" value="LOGIN">
                <div class="input-group">
                    <label for="loginEmail">Email ID</label>
                    <input type="email" id="loginEmail" name="email" required>
                    <span class="field-error" id="loginEmailError"></span>
                </div>
                <div class="input-group">
                    <label for="loginPassword">Password</label>
                    <input type="password" id="loginPassword" name="password" required>
                    <span class="field-error" id="loginPasswordError"></span>
                </div>
                <button type="submit" id="loginSubmitBtn" class="submit-btn">SECURE LOGIN</button>
            </form>
        </div>

        <!-- SIGNUP FORM with Hackathon Mock OTP -->
        <div id="signup-form" class="form-section">
            <form action="LoginServlet" method="post" id="registerForm" novalidate>
                <input type="hidden" name="action" value="SIGNUP">
                <div class="input-group">
                    <label for="signupEmail">Email ID</label>
                    <input type="email" id="signupEmail" name="email" required>
                    <span class="field-error" id="signupEmailError"></span>
                </div>
                <div class="input-group">
                    <label for="signupPassword">Password</label>
                    <input type="password" id="signupPassword" name="password" required>
                    <span class="info-hint">At least 8 characters with uppercase, lowercase, and a digit.</span>
                    <span class="field-error" id="signupPasswordError"></span>
                </div>

                <!-- Mock OTP Flow -->
                <div class="input-group" id="phone-group">
                    <label for="mobile">Mobile Number</label>
                    <input type="tel" id="mobile" placeholder="+91 XXXXX XXXXX" required>
                    <span class="field-error" id="mobileError"></span>
                    <button type="button" id="sendOtpBtn" class="otp-btn" onclick="sendMockOTP()">Send Free OTP</button>
                </div>

                <div class="input-group otp-group" id="otp-group">
                    <label for="otp-input" class="otp-label">Enter the OTP sent to your phone</label>
                    <input type="text" id="otp-input" placeholder="Enter 4-digit OTP">
                    <span class="field-error" id="otpError"></span>
                    <button type="button" id="verifyRegisterBtn" class="submit-btn submit-btn-success" onclick="verifyOTP()">Verify &amp; Register</button>
                </div>
            </form>
        </div>

        <div class="divider">OR CONTINUE WITH</div>

        <!-- Official Google Sign-In -->
        <div id="g_id_onload"
             data-client_id="<%= HtmlEscapeUtil.escapeHtml(googleClientId) %>"
             data-context="signin" data-ux_mode="popup" data-callback="handleGoogleLogin" data-auto_prompt="false">
        </div>
        <div class="g_id_signin google-signin-wrap" data-type="standard" data-shape="rectangular" data-theme="outline" data-text="signin_with" data-size="large" data-logo_alignment="center"></div>

        <!-- Hidden form for Google ID Token -->
        <form id="googleForm" action="LoginServlet" method="POST" class="hidden-form">
            <input type="hidden" name="action" value="GOOGLE">
            <input type="hidden" name="idToken" id="googleIdToken">
        </form>
    </div>

    <script>
        const EMAIL_REGEX = /^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/;

        function setFieldError(inputEl, errorEl, message) {
            if (message) {
                inputEl.classList.add('input-invalid');
                errorEl.textContent = message;
                return false;
            }
            inputEl.classList.remove('input-invalid');
            errorEl.textContent = '';
            return true;
        }

        function isStrongPassword(password) {
            return password.length >= 8 && /[A-Z]/.test(password) && /[a-z]/.test(password) && /[0-9]/.test(password);
        }

        function switchTab(tabName) {
            document.querySelectorAll('.tab').forEach(t => t.classList.remove('active'));
            document.querySelectorAll('.form-section').forEach(f => f.classList.remove('active'));

            if (tabName === 'login') {
                document.querySelectorAll('.tab')[0].classList.add('active');
                document.getElementById('login-form').classList.add('active');
            } else {
                document.querySelectorAll('.tab')[1].classList.add('active');
                document.getElementById('signup-form').classList.add('active');
            }
        }

        document.getElementById('loginFormElement').addEventListener('submit', function (event) {
            const emailEl = document.getElementById('loginEmail');
            const passEl = document.getElementById('loginPassword');
            const emailOk = setFieldError(
                emailEl,
                document.getElementById('loginEmailError'),
                EMAIL_REGEX.test(emailEl.value.trim()) ? '' : 'Please enter a valid email address.'
            );
            const passOk = setFieldError(
                passEl,
                document.getElementById('loginPasswordError'),
                passEl.value.trim() ? '' : 'Password is required.'
            );
            if (!emailOk || !passOk) {
                event.preventDefault();
                return;
            }
            const btn = document.getElementById('loginSubmitBtn');
            btn.disabled = true;
            btn.classList.add('is-loading');
            btn.textContent = 'Signing in...';
        });

        let generatedOTP = "";
        function sendMockOTP() {
            const emailEl = document.getElementById('signupEmail');
            const passEl = document.getElementById('signupPassword');
            const mobileEl = document.getElementById('mobile');

            const emailOk = setFieldError(
                emailEl,
                document.getElementById('signupEmailError'),
                EMAIL_REGEX.test(emailEl.value.trim()) ? '' : 'Please enter a valid email address.'
            );
            const passOk = setFieldError(
                passEl,
                document.getElementById('signupPasswordError'),
                isStrongPassword(passEl.value)
                    ? ''
                    : 'Use at least 8 characters with uppercase, lowercase, and a digit.'
            );
            const digitsOnly = mobileEl.value.replace(/\D/g, '');
            const mobileOk = setFieldError(
                mobileEl,
                document.getElementById('mobileError'),
                digitsOnly.length >= 10 ? '' : 'Please enter a valid 10-digit mobile number.'
            );

            if (!emailOk || !passOk || !mobileOk) {
                return;
            }

            generatedOTP = Math.floor(1000 + Math.random() * 9000).toString();
            alert("MOCK SMS RECEIVED on " + mobileEl.value.trim() + ":\n\nYour TravelPlatform verification code is: " + generatedOTP + "\n\n(Note: This is a simulated OTP for local demo).");

            document.getElementById("phone-group").style.display = "none";
            document.getElementById("otp-group").classList.add("is-visible");
        }

        function verifyOTP() {
            const otpEl = document.getElementById("otp-input");
            const otpErrorEl = document.getElementById("otpError");
            if (otpEl.value.trim() !== generatedOTP) {
                setFieldError(otpEl, otpErrorEl, "Incorrect OTP. Please try again.");
                return;
            }
            setFieldError(otpEl, otpErrorEl, "");
            const btn = document.getElementById("verifyRegisterBtn");
            btn.disabled = true;
            btn.classList.add("is-loading");
            btn.textContent = "Creating account...";
            document.getElementById("registerForm").submit();
        }

        function handleGoogleLogin(response) {
            document.getElementById('googleIdToken').value = response.credential;
            document.getElementById('googleForm').submit();
        }
    </script>
</body>
</html>

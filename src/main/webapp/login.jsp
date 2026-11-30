<%@ page contentType="text/html;charset=UTF-8" language="java" isELIgnored="true" %>
<%@ page import="com.Travel.config.AppConfig" %>
<%@ page import="com.Travel.util.HtmlEscapeUtil" %>
<%
    String errorMsg = (String) request.getAttribute("errorMessage");
    String activeTab = (String) request.getAttribute("activeTab");
    boolean isSignupActive = "signup".equalsIgnoreCase(activeTab);
    String submittedEmail = (String) request.getAttribute("submittedEmail");
    if (submittedEmail == null) {
        submittedEmail = "";
    }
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
    <link rel="stylesheet" href="https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.4.0/css/all.min.css">
    <link rel="stylesheet" href="css/style.css">
    <script>
        (function () {
            if (localStorage.getItem('travelPlatformTheme') === 'dark') {
                document.documentElement.setAttribute('data-theme', 'dark');
            }
        })();
    </script>
    <script src="https://accounts.google.com/gsi/client" async defer></script>
</head>
<body class="auth-page">
    <div class="auth-container">
        <div class="auth-header-row">
            <h2 class="auth-title">TravelPlatform</h2>
            <button type="button" id="themeToggleBtn" class="theme-toggle-btn theme-toggle-btn-surface" onclick="toggleTheme()" aria-label="Toggle dark mode">
                <i class="fa-solid fa-moon"></i> <span>Dark</span>
            </button>
        </div>

        <!-- Server & Summary Error Message Display -->
        <div id="authErrorMsg" class="error-msg<%= errorMsg != null ? " is-visible" : "" %>">
            <%= errorMsg != null ? HtmlEscapeUtil.escapeHtml(errorMsg) : "" %>
        </div>

        <!-- Login / Signup Tabs -->
        <div class="tab-container">
            <div class="tab<%= !isSignupActive ? " active" : "" %>" onclick="switchTab('login')">LOGIN</div>
            <div class="tab<%= isSignupActive ? " active" : "" %>" onclick="switchTab('signup')">SIGN UP</div>
        </div>

        <!-- LOGIN FORM -->
        <div id="login-form" class="form-section<%= !isSignupActive ? " active" : "" %>">
            <form action="LoginServlet" method="post" id="loginFormElement" novalidate>
                <input type="hidden" name="action" value="LOGIN">
                <div class="input-group">
                    <label for="loginEmail">Email ID</label>
                    <input type="email" id="loginEmail" name="email" value="<%= !isSignupActive ? HtmlEscapeUtil.escapeHtml(submittedEmail) : "" %>" required>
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

        <!-- SIGNUP FORM with Password Strength Indicator & Mock OTP -->
        <div id="signup-form" class="form-section<%= isSignupActive ? " active" : "" %>">
            <form action="LoginServlet" method="post" id="registerForm" novalidate>
                <input type="hidden" name="action" value="SIGNUP">
                <div class="input-group">
                    <label for="signupEmail">Email ID</label>
                    <input type="email" id="signupEmail" name="email" value="<%= isSignupActive ? HtmlEscapeUtil.escapeHtml(submittedEmail) : "" %>" required>
                    <span class="field-error" id="signupEmailError"></span>
                </div>
                <div class="input-group">
                    <label for="signupPassword">Password</label>
                    <input type="password" id="signupPassword" name="password" required>
                    <div class="strength-meter" aria-hidden="true">
                        <div id="passwordStrengthBar" class="strength-bar"></div>
                    </div>
                    <span id="passwordStrengthLabel" class="strength-label">Password strength: Enter a password</span>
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

        function updateThemeButton() {
            const btn = document.getElementById('themeToggleBtn');
            if (!btn) return;
            const isDark = document.documentElement.getAttribute('data-theme') === 'dark';
            btn.innerHTML = isDark
                ? '<i class="fa-solid fa-sun"></i> <span>Light</span>'
                : '<i class="fa-solid fa-moon"></i> <span>Dark</span>';
        }

        function toggleTheme() {
            const isDark = document.documentElement.getAttribute('data-theme') === 'dark';
            const nextTheme = isDark ? 'light' : 'dark';
            if (nextTheme === 'dark') {
                document.documentElement.setAttribute('data-theme', 'dark');
            } else {
                document.documentElement.removeAttribute('data-theme');
            }
            localStorage.setItem('travelPlatformTheme', nextTheme);
            updateThemeButton();
        }
        updateThemeButton();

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

        function showSummaryError(message) {
            const box = document.getElementById('authErrorMsg');
            if (!box) return;
            if (message) {
                box.textContent = message;
                box.classList.add('is-visible');
            } else {
                box.textContent = '';
                box.classList.remove('is-visible');
            }
        }

        function isStrongPassword(password) {
            return password.length >= 8 && /[A-Z]/.test(password) && /[a-z]/.test(password) && /[0-9]/.test(password);
        }

        function evaluatePasswordStrength(password) {
            if (!password) {
                return { label: 'Enter a password', cls: '' };
            }
            let score = 0;
            if (password.length >= 8) score++;
            if (/[A-Z]/.test(password) && /[a-z]/.test(password)) score++;
            if (/[0-9]/.test(password)) score++;
            if (password.length >= 10 && /[^A-Za-z0-9]/.test(password)) score++;

            if (score >= 4) return { label: 'Strong', cls: 'strength-strong' };
            if (score === 3) return { label: 'Good', cls: 'strength-good' };
            if (score === 2) return { label: 'Fair', cls: 'strength-fair' };
            return { label: 'Weak', cls: 'strength-weak' };
        }

        document.getElementById('signupPassword').addEventListener('input', function () {
            const result = evaluatePasswordStrength(this.value);
            const bar = document.getElementById('passwordStrengthBar');
            const label = document.getElementById('passwordStrengthLabel');
            bar.className = 'strength-bar' + (result.cls ? ' ' + result.cls : '');
            label.textContent = 'Password strength: ' + result.label;
        });

        function switchTab(tabName) {
            document.querySelectorAll('.tab').forEach(function (t) { t.classList.remove('active'); });
            document.querySelectorAll('.form-section').forEach(function (f) { f.classList.remove('active'); });
            showSummaryError('');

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
                showSummaryError('Please fix the highlighted login fields before continuing.');
                event.preventDefault();
                return;
            }
            showSummaryError('');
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
                showSummaryError('Please fix the highlighted signup fields before requesting an OTP.');
                return;
            }
            showSummaryError('');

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
                showSummaryError("Verification code does not match.");
                return;
            }
            setFieldError(otpEl, otpErrorEl, "");
            showSummaryError("");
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

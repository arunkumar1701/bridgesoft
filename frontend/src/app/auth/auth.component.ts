import { Component, inject, OnInit, AfterViewInit, OnDestroy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterModule } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { OtpService } from '../core/otp.service';

@Component({
  selector: 'app-auth',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterModule],
  templateUrl: './auth.component.html',
  styleUrl: './auth.component.css'
})
export class AuthComponent implements OnInit, AfterViewInit {
  private fb = inject(FormBuilder);
  private authService = inject(AuthService);
  public otpService = inject(OtpService);
  private router = inject(Router);

  isLoading = false;
  errorMessage = '';
  activeView: 'login' | 'signup' | 'forgot-password' | 'otp' = 'login';
  isAnimating = false;
  showAdminFields = false;

  loginForm: FormGroup = this.fb.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required]],
    countryCode: ['+91'],
    phoneNumber: [''],
    otp: [''],
    adminSecret: ['']
  });

  ngOnInit() {
    if (this.router.url.includes('/signup')) {
      this.activeView = 'signup';
    }
  }

  ngAfterViewInit() {
    this.otpService.setupRecaptcha('recaptcha-container');
  }

  toggleView(view: 'login' | 'signup' | 'forgot-password' | 'otp') {
    this.isAnimating = true;
    this.errorMessage = '';
    setTimeout(() => {
      this.activeView = view;
      this.isAnimating = false;
      // Re-init recaptcha if container changed
      setTimeout(() => this.otpService.setupRecaptcha('recaptcha-container'), 100);
    }, 300);
  }

  async onSubmit() {
    this.errorMessage = '';
    const { email, password, phoneNumber, otp } = this.loginForm.value;

    if (!email || !password) {
      this.errorMessage = 'Email and Password are required.';
      return;
    }

    // Manual Password Strength Check for Signup
    if (this.activeView === 'signup') {
      const strongPass = /^(?=.*[!@#$%^&*])(?=.*[a-zA-Z]).{8,}$/;
      if (!strongPass.test(password)) {
        this.errorMessage = 'Password must be 8+ chars and include a special character.';
        return;
      }
      if (!phoneNumber) {
        this.errorMessage = 'Phone number is required for registration.';
        return;
      }
    }

    this.isLoading = true;
    this.errorMessage = '';

    try {
      if (this.activeView === 'login') {
        if (!this.otpService.recaptchaVerified) {
          this.errorMessage = 'Please check the "I\'m not a robot" checkbox.';
          this.isLoading = false;
          return;
        }
        const credentials = {
          email: this.loginForm.value.email,
          password: this.loginForm.value.password
        };
        this.authService.login(credentials).subscribe({
          next: (res: any) => {
            this.router.navigate([res.user.role === 'ADMIN' ? '/admin' : '/dashboard']);
          },
          error: (err: any) => {
            this.isLoading = false;
            this.errorMessage = 'Authentication failed. Check your email/password.';
          }
        });
      } else if (this.activeView === 'signup') {
        if (!this.otpService.recaptchaVerified) {
          this.errorMessage = 'Please check the "I\'m not a robot" checkbox.';
          this.isLoading = false;
          return;
        }
        const countryCode = this.loginForm.value.countryCode;
        let phone = this.loginForm.value.phoneNumber.trim();
        
        if (!phone.startsWith('+')) {
          phone = countryCode + phone.replace(/[\s\-]/g, '');
        } else {
          phone = phone.replace(/[\s\-]/g, '');
        }

        await this.otpService.sendOtp(phone);
        this.toggleView('otp');
        this.isLoading = false;
      } else if (this.activeView === 'otp') {
        const otpCode = this.loginForm.value.otp;
        const verified = await this.otpService.verifyOtp(otpCode);
        
        if (verified) {
          const rawPhone = this.loginForm.value.phoneNumber.trim();
          const countryCode = this.loginForm.value.countryCode;
          const cleanedPhone = rawPhone.startsWith('+') ? 
                              rawPhone.replace(/[\s\-]/g, '') : 
                              (countryCode + rawPhone.replace(/[\s\-]/g, ''));

          const registrationData = {
            email: this.loginForm.value.email,
            password: this.loginForm.value.password,
            phoneNumber: cleanedPhone,
            role: this.loginForm.value.adminSecret === 'VISION_ADMIN_2025' ? 'ADMIN' : 'USER'
          };
          
          this.authService.register(registrationData).subscribe({
            next: (res: any) => {
              this.router.navigate([res.user.role === 'ADMIN' ? '/admin' : '/dashboard']);
            },
            error: (err: any) => {
              this.isLoading = false;
              if (err.status === 409 || err.status === 400) {
                 this.errorMessage = 'User already exists. Try logging in or go back.';
              } else {
                 this.errorMessage = 'Registration encountered an error. Please contact support.';
              }
            }
          });
        }
      }
    } catch (error: any) {
      this.isLoading = false;
      this.errorMessage = error.message || 'Verification failed. Try again.';
      this.otpService.setupRecaptcha('recaptcha-container');
    }
  }

  async handleGoogleSignIn() {
    if (!this.otpService.recaptchaVerified) {
      this.errorMessage = 'Please check the "I\'m not a robot" checkbox.';
      return;
    }
    try {
      this.isLoading = true;
      const user = await this.otpService.signInWithGoogle();
      if (!user) throw new Error('Canceled or no user returned.');

      this.authService.socialLogin(user.email).subscribe({
        next: (res: any) => this.router.navigate([res.user.role === 'ADMIN' ? '/admin' : '/dashboard']),
        error: (err: any) => {
          this.isLoading = false;
          this.errorMessage = 'Account sync failed. Please try standard login.';
        }
      });
    } catch (error: any) {
      this.isLoading = false;
      if (error.code === 'auth/popup-closed-by-user') {
        this.errorMessage = 'Sign-in window was closed before completion.';
      } else {
        this.errorMessage = 'Google Sign-In failed.';
      }
    }
  }

  async handleAppleSignIn() {
    if (!this.otpService.recaptchaVerified) {
      this.errorMessage = 'Please check the "I\'m not a robot" checkbox.';
      return;
    }
    try {
      this.isLoading = true;
      const user = await this.otpService.signInWithApple();
      if (!user) throw new Error('Canceled or no user returned.');

      this.authService.socialLogin(user.email).subscribe({
        next: (res: any) => this.router.navigate([res.user.role === 'ADMIN' ? '/admin' : '/dashboard']),
        error: (err: any) => {
          this.isLoading = false;
          this.errorMessage = 'Account sync failed. Please try standard login.';
        }
      });
    } catch (error: any) {
      this.isLoading = false;
      if (error.code === 'auth/popup-closed-by-user') {
        this.errorMessage = 'Sign-in window was closed before completion.';
      } else {
        this.errorMessage = 'Apple Sign-In failed.';
      }
    }
  }
}

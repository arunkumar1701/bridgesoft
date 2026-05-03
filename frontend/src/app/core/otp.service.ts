import { Injectable } from '@angular/core';
import { 
  RecaptchaVerifier, 
  signInWithPhoneNumber, 
  ConfirmationResult,
  GoogleAuthProvider,
  signInWithPopup,
  OAuthProvider
} from 'firebase/auth';
import { auth } from '../../firebase.config';

@Injectable({
  providedIn: 'root'
})
export class OtpService {
  private confirmationResult: ConfirmationResult | null = null;
  private recaptchaVerifier: RecaptchaVerifier | null = null;
  public recaptchaVerified = false;

  setupRecaptcha(containerId: string): void {
    const windowRay = (window as any);
    if (windowRay.recaptchaVerifier) {
      try {
        windowRay.recaptchaVerifier.clear();
      } catch (e) {}
    }
    
    try {
      this.recaptchaVerified = false;
      windowRay.recaptchaVerifier = new RecaptchaVerifier(auth, containerId, {
        size: 'normal',
        callback: (response: any) => {
          console.log('reCAPTCHA solved');
          this.recaptchaVerified = true;
        },
        'expired-callback': () => {
          this.recaptchaVerified = false;
        }
      });
      windowRay.recaptchaVerifier.render();
      this.recaptchaVerifier = windowRay.recaptchaVerifier;
    } catch (error) {
      console.error('reCAPTCHA initialization failed', error);
    }
  }

  async sendOtp(phoneNumber: string): Promise<void> {
    const verifier = (window as any).recaptchaVerifier;
    if (!verifier) {
      throw new Error('reCAPTCHA not ready. Please refresh.');
    }

    try {
      this.confirmationResult = await signInWithPhoneNumber(
        auth, 
        phoneNumber, 
        verifier
      );
      console.log('OTP sent to', phoneNumber);
    } catch (error: any) {
      console.error('Error sending OTP', error);
      if (verifier) verifier.render();
      throw error;
    }
  }

  async verifyOtp(otpCode: string): Promise<boolean> {
    if (!this.confirmationResult) {
      throw new Error('No confirmation result found');
    }

    try {
      const result = await this.confirmationResult.confirm(otpCode);
      return !!result.user;
    } catch (error) {
      console.error('Error verifying OTP', error);
      throw error;
    }
  }

  async signInWithGoogle(): Promise<any> {
    const provider = new GoogleAuthProvider();
    try {
      const result = await signInWithPopup(auth, provider);
      return result.user;
    } catch (error) {
      console.error('Google Sign-In failed', error);
      throw error;
    }
  }

  async signInWithApple(): Promise<any> {
    const provider = new OAuthProvider('apple.com');
    try {
      const result = await signInWithPopup(auth, provider);
      return result.user;
    } catch (error) {
      console.error('Apple Sign-In failed', error);
      throw error;
    }
  }
}

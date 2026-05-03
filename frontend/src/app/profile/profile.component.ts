import { Component, inject, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { AuthService } from '../core/auth.service';

@Component({
  selector: 'app-profile',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './profile.component.html',
  styleUrl: './profile.component.css'
})
export class ProfileComponent implements OnInit {
  private authService = inject(AuthService);
  user: any = null;

  ngOnInit() {
    this.authService.user$.subscribe(u => this.user = u);
  }

  editProfile() {
    alert("Profile editing is currently restricted by the administrator. Please contact support to update your details.");
  }

  deleteAccount() {
    if(confirm("Are you sure you want to delete your account? This action cannot be undone.")) {
      alert("Account deletion request submitted to the administrator.");
    }
  }
}

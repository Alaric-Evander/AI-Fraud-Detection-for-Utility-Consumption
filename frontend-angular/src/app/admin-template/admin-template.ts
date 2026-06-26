import { Component } from '@angular/core';
import { Auth } from '../services/auth';

@Component({
  selector: 'app-admin-template',
  standalone: false,
  templateUrl: './admin-template.html',
  styleUrl: './admin-template.css',
})
export class AdminTemplate {
  constructor(public auth: Auth){

  }

  get roleLabel(): string {
    return this.auth.isAdmin() ? 'Admin' : 'User';
  }

  get userInitial(): string {
    return (this.auth.username ?? 'U').slice(0, 1).toUpperCase();
  }

  logout(){
    this.auth.logout();
  }
}

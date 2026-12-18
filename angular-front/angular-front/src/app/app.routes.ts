import { inject } from '@angular/core';
import { Routes } from '@angular/router';
import { Accounts } from './accounts/accounts';
import { Bot } from './bot/bot';
import { Credits } from './credits/credits';
import { Notifications } from './notifications/notifications';
import { AuthService } from './services/auth';
import { roleGuard } from './guards/role-guard';

export const routes: Routes = [
  // page d'accueil selon le rôle (le conseiller aura sa page au step 8)
  { path: '', pathMatch: 'full', redirectTo: () => (inject(AuthService).isClient() ? 'credits' : 'accounts') },
  { path: 'accounts', component: Accounts },
  { path: 'bot', component: Bot },
  { path: 'credits', component: Credits, canActivate: [roleGuard('CLIENT')] },
  { path: 'notifications', component: Notifications, canActivate: [roleGuard('CLIENT')] },
];

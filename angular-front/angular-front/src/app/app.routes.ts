import { inject } from '@angular/core';
import { Routes } from '@angular/router';
import { Accounts } from './accounts/accounts';
import { Bot } from './bot/bot';
import { Credits } from './credits/credits';
import { Notifications } from './notifications/notifications';
import { Telegram } from './telegram/telegram';
import { Advisor } from './advisor/advisor';
import { Dashboard } from './dashboard/dashboard';
import { AuthService } from './services/auth';
import { roleGuard } from './guards/role-guard';

export const routes: Routes = [
  // page d'accueil selon le rôle (le conseiller aura sa page au step 8)
  { path: '', pathMatch: 'full', redirectTo: () => (inject(AuthService).isAdvisor() ? 'advisor' : inject(AuthService).isClient() ? 'credits' : 'accounts') },
  { path: 'accounts', component: Accounts },
  { path: 'bot', component: Bot },
  { path: 'credits', component: Credits, canActivate: [roleGuard('CLIENT')] },
  { path: 'notifications', component: Notifications, canActivate: [roleGuard('CLIENT')] },
  { path: 'telegram', component: Telegram, canActivate: [roleGuard('CLIENT')] },
  { path: 'advisor', component: Advisor, canActivate: [roleGuard('ADVISOR')] },
  { path: 'dashboard', component: Dashboard, canActivate: [roleGuard('ADVISOR')] },
];

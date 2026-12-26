import { Routes } from '@angular/router';
import {Accounts} from './accounts/accounts';
import {BotUi} from './bot-ui/bot-ui';
import {MyCredits} from './my-credits/my-credits';
import {CreditForm} from './credit-form/credit-form';
import {AdvisorCredits} from './advisor-credits/advisor-credits';
import {roleGuard} from './guards/role-guard';
import {Dashboard} from './dashboard/dashboard';
import {Notifications} from './notifications/notifications';
import {TelegramLink} from './telegram-link/telegram-link';

export const routes: Routes = [
  {path:"accounts", component : Accounts},
  {path:"bot", component : BotUi},
  { path: 'credits/new', component: CreditForm, canActivate: [roleGuard('CLIENT')] },
  { path: 'credits', component: MyCredits, canActivate: [roleGuard('CLIENT')] },
  { path: 'advisor/credits', component: AdvisorCredits, canActivate: [roleGuard('CONSEILLER')] },
  { path: 'advisor/dashboard', component: Dashboard, canActivate: [roleGuard('CONSEILLER')] },
  { path: 'notifications', component: Notifications, canActivate: [roleGuard('CLIENT')] },
  { path: 'telegram', component: TelegramLink, canActivate: [roleGuard('CLIENT')] },
];

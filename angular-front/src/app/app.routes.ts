import { Routes } from '@angular/router';
import {Accounts} from './accounts/accounts';
import {BotUi} from './bot-ui/bot-ui';
import {MyCredits} from './my-credits/my-credits';
import {CreditForm} from './credit-form/credit-form';

export const routes: Routes = [
  {path:"accounts", component : Accounts},
  {path:"bot", component : BotUi},
  { path: 'credits/new', component: CreditForm },
  { path: 'credits', component: MyCredits }
];

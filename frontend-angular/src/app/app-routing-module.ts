import { NgModule } from '@angular/core';
import { RouterModule, Routes } from '@angular/router';
import { Profile } from './profile/profile';
import { Login } from './login/login';
import { Dashboard } from './dashboard/dashboard';
import { History } from './history/history';
import { Contracts } from './contracts/contracts';
import { UserManagement } from './user-management/user-management';
import { ActivityHistory } from './activity-history/activity-history';
import { AdminTemplate } from './admin-template/admin-template';
import { AuthGuard } from './guards/auth-guard';
import { AuthorizationGuard } from './guards/authorization-guard';
const routes: Routes = [
  {path : "", component: Login},
  {path : "login", component: Login},
  {path : "admin", component: AdminTemplate,
    canActivate:[AuthGuard],
     children: [
      {path : "", redirectTo: "dashboard", pathMatch: "full"},
      {path : "profile", component: Profile},
      {path : "dashboard", component: Dashboard},
      {path : "prediction-history", component: History},
      {path : "history", component: ActivityHistory, canActivate: [AuthorizationGuard], data: {roles: ['ADMIN']}},
      {path : "contracts", component: Contracts},
      {path : "users", component: UserManagement, canActivate: [AuthorizationGuard], data: {roles: ['ADMIN']}},
  ]},
  {path : "**", redirectTo: "login"},

];

@NgModule({
  imports: [RouterModule.forRoot(routes)],
  exports: [RouterModule],
})
export class AppRoutingModule {}

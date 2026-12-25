import {inject, Injectable} from '@angular/core';
import {ClientNotification} from '../model/notification.model';
import {HttpClient} from '@angular/common/http';

@Injectable({
  providedIn: 'root',
})
export class NotificationApi {
  private http = inject(HttpClient);

  mine() {
    return this.http.get<ClientNotification[]>('http://localhost:9999/NOTIFICATION-SERVICE/notifications/me');
  }
}

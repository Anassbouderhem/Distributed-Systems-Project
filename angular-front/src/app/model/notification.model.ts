export interface ClientNotification {
  id: number;
  reference: string;
  status: 'ACCEPTEE' | 'REFUSEE';
  message: string;
  createdAt: string;
}

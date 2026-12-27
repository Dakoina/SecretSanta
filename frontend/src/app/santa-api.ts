import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Service, inject } from '@angular/core';
import { firstValueFrom } from 'rxjs';

export type Guest = { name: string; email: string };
export type Project = { title: string; budget: number; guests: Guest[] };
export type Overview = {
  version: number;
  preview: boolean;
  started: boolean;
  closed: boolean;
  title: string;
  budget: number | null;
  deliveries: (Guest & { sent: boolean; expires: number })[];
};
export type Ticket = {
  title: string;
  budget: number;
  name: string;
  recipient: string;
  wishes: string;
  recipientWishes: string;
  expires: number;
};

export function euros(amount: number) {
  return new Intl.NumberFormat('nl-BE', {
    style: 'currency',
    currency: 'EUR',
    minimumFractionDigits: Number.isInteger(amount) ? 0 : 2,
  }).format(amount);
}

export function deadline(timestamp: number) {
  return new Intl.DateTimeFormat('nl-BE', {
    timeZone: 'Europe/Brussels',
    day: 'numeric',
    month: 'long',
    hour: '2-digit',
    minute: '2-digit',
  }).format(timestamp);
}

export function problem(error: unknown): string {
  return error instanceof HttpErrorResponse && error.error?.message
    ? error.error.message
    : 'Even geen verbinding. Probeer het zo opnieuw.';
}

@Service()
export class SantaApi {
  private readonly http = inject(HttpClient);

  private request<T>(key: string, method: string, path: string, body?: unknown, version?: number) {
    const headers: Record<string, string> = { Authorization: 'Bearer ' + key };
    if (version !== undefined) headers['X-Draw-Version'] = String(version);
    return firstValueFrom(
      this.http.request<T>(method, '/api/' + path, {
        headers,
        body,
      }),
    );
  }

  status(key: string) {
    return this.request<Overview>(key, 'GET', 'admin');
  }
  start(key: string, project: Project, version: number) {
    return this.request<Overview>(key, 'POST', 'admin', project, version);
  }
  resend(key: string, index: number, version: number) {
    return this.request<Overview>(key, 'POST', 'admin/resend/' + index, undefined, version);
  }
  close(key: string, version: number) {
    return this.request<Overview>(key, 'DELETE', 'admin', undefined, version);
  }
  ticket(key: string) {
    return this.request<Ticket>(key, 'GET', 'ticket');
  }
  save(key: string, wishes: string) {
    return this.request<Ticket>(key, 'PUT', 'ticket', { wishes });
  }
}

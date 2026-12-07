import {DestroyRef, Injectable, computed, effect, inject, signal} from '@angular/core';
import {CloudConnection} from './cloud-api';
import {CLOUD_DEMO_ENABLED, DemoCloudApi, fixtureAccountStatus} from './cloud-demo-api';
import {HttpClient} from '@angular/common/http';
import {firstValueFrom, timeout} from 'rxjs';

export type AccountStatus = {
  state: 'signed_out' | 'signing_in' | 'signed_in' | 'sign_in_required' | 'unavailable';
  displayName?: string; email?: string; accountUrl?: string; environment?: string;
  expiresAt?: number; renewable?: boolean; operationId?: string; message?: string;
  dashboardUrl?: string; sessionsUrl?: string; pendingAction?: 'sign_out_everywhere';
  issue?: string; retryAt?: number; retryAtByAction?: Partial<Record<AccountAction, number>>;
};
export type AccountAction = 'login' | 'login-another' | 'logout' | 'cancel' | 'refresh' | 'logout-everywhere' | 'cancel-browser' | 'check' | 'check-interactive';
type Reply = {account?: AccountStatus; error?: {code: string; message: string; retryAt?: number}};

export function accountLink(value?: string): string | undefined {
  try {
    const url = new URL(value || '');
    const local = url.hostname === 'localhost' || url.hostname.endsWith('.localhost') || url.hostname === '127.0.0.1' || url.hostname === '[::1]';
    return !url.username && !url.password && (url.protocol === 'https:' || url.protocol === 'http:' && local) ? url.href : undefined;
  } catch { return undefined; }
}

export function accountDashboardLink(value?:string):string|undefined {
  const trusted=accountLink(value);if(!trusted)return undefined;
  const url=new URL(trusted);url.pathname=url.pathname.replace(/\/?$/,'/');url.search='';url.hash='';return url.href;
}

/** One shared projection; status and startup never inspect credentials or contact Cloud. */
@Injectable({providedIn: 'root'})
export class AccountConnection {
  readonly account = signal<AccountStatus | undefined>(undefined);
  readonly dashboardUrl = computed(()=>accountDashboardLink(this.account()?.dashboardUrl ?? (window as Window & {fluxzeroDashboardUrl?:string}).fluxzeroDashboardUrl));
  readonly message = signal('');
  readonly issue = signal('');
  readonly busy = signal(false);
  readonly activeAction = signal<AccountAction | undefined>(undefined);
  readonly signedIn = computed(() => this.account()?.state === 'signed_in');
  private readonly http = inject(HttpClient);
  private readonly cloudDemo = inject(CloudConnection);
  private readonly fixtureEnabled=inject(CLOUD_DEMO_ENABLED);
  private readonly fixture=inject(DemoCloudApi);
  private timer?: ReturnType<typeof setTimeout>;
  private readonly deadlines = signal<Partial<Record<AccountAction, number>>>({});
  private readonly clock = signal(Date.now());
  private countdown?: ReturnType<typeof setTimeout>;
  private statusRequest?: Promise<void>;
  private started = false;
  private destroyed = false;
  private request = 0;
  private readonly returned = () => {if(document.visibilityState !== 'hidden') void this.load(true);};

  constructor() {
    if(this.fixtureEnabled) effect(()=>{
      const state=this.fixture.session();
      if(state) {
        this.account.set(fixtureAccountStatus(state));
        this.issue.set(state.account === 'locked' ? 'storage_locked' : '');
      }
    });
    window.addEventListener('focus', this.returned);
    document.addEventListener('visibilitychange', this.returned);
    inject(DestroyRef).onDestroy(() => {
      this.destroyed = true; ++this.request; clearTimeout(this.timer); clearTimeout(this.countdown);
      window.removeEventListener('focus', this.returned);
      document.removeEventListener('visibilitychange', this.returned);
    });
  }
  initialize() {if(!this.started) {this.started = true;if(this.fixtureEnabled) this.cloudDemo.initialize();else void this.load();}}
  async load(checkPending = false) {
    if(this.fixtureEnabled) {await this.cloudDemo.call({action:'status'});return;}
    if(this.busy() || this.destroyed) return;
    const pending = this.statusRequest ||= this.call('status');
    try {await pending;} finally {if(this.statusRequest === pending) this.statusRequest = undefined;}
  }
  retrySeconds(action: AccountAction): number {
    this.clock(); // Re-evaluate the view at each countdown boundary, including the deadline.
    return Math.max(0, Math.ceil(((this.deadlines()[action] ?? 0) - Date.now()) / 1000));
  }

  private tickCountdown() {
    clearTimeout(this.countdown);
    const now = Date.now();
    this.clock.set(now);
    const remaining = Object.values(this.deadlines()).map(deadline => deadline - now).filter(ms => ms > 0);
    if (remaining.length) {
      this.countdown = setTimeout(() => this.tickCountdown(), Math.min(...remaining.map(ms => ms % 1000 || 1000)));
    } else if (this.issue() === 'rate_limited') {
      this.issue.set('');
      this.message.set('');
    }
  }

  async act(action: AccountAction) {
    if (this.retrySeconds(action) > 0) return;
    if(this.fixtureEnabled) {
      if(this.busy() || this.destroyed)return;
      const mapped=action === 'logout' || action === 'logout-everywhere' ? 'sign-out' : action === 'check-interactive' ? 'unlock' : action.startsWith('login') ? 'sign-in' : 'status';
      this.busy.set(true);
      try{await this.cloudDemo.call({action:mapped});if(this.cloudDemo.error())this.message.set(this.cloudDemo.error());}
      catch{this.message.set('Account features are unavailable. Try again shortly.');}
      finally{this.busy.set(false);}
      return;
    }
    if(this.busy() || this.destroyed) return;
    this.busy.set(true);
    this.activeAction.set(action);
    try {await this.call(action);} finally {this.busy.set(false);this.activeAction.set(undefined);}
  }
  private async call(action: AccountAction | 'status') {
    const request = ++this.request;
    clearTimeout(this.timer);
    try {
      const body = ['login','login-another','logout-everywhere'].includes(action)
        ? {returnTo: location.origin + location.pathname + location.hash} : {};
      const reply = await firstValueFrom(this.http.post<Reply>(`account/${action}`, body, {headers: {'X-Fluxzero-Console': '1'}})
        .pipe(timeout(action === 'status' ? 3000 : 25000)));
      if(this.destroyed || request !== this.request) return;
      if(reply.account) this.account.set(reply.account);
      else if(reply.error && !this.account()) this.account.set({state:'unavailable'});
      const waits = {...(reply.account ? reply.account.retryAtByAction : this.deadlines())};
      if (action !== 'status' && reply.error?.code === 'rate_limited' && reply.error.retryAt)
        waits[action] = reply.error.retryAt;
      this.deadlines.set(waits);
      this.message.set(reply.error?.code === 'rate_limited' ? '' : reply.error?.message || '');
      this.issue.set(reply.error?.code || reply.account?.issue || '');
      this.tickCountdown();
    } catch {
      if(!this.destroyed && request === this.request) {
        this.message.set('Account features are unavailable. Try again shortly.');
        if(!this.account()) this.account.set({state:'unavailable'});
      }
    }
    if(!this.destroyed && request === this.request && (this.account()?.state === 'signing_in' || this.account()?.pendingAction === 'sign_out_everywhere'))
      this.timer = setTimeout(() => void this.load(), 1000);
  }
}

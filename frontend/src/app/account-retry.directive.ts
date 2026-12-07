import {DestroyRef, Directive, ElementRef, computed, effect, inject, input, signal} from '@angular/core';
import {AccountAction, AccountConnection} from './account-connection';

let nextTip = 0;

/** Keep a waiting action focusable so mouse, keyboard and touch users can discover when it returns. */
@Directive({selector: 'button[accountRetry]', standalone: true, host: {
  '[attr.aria-disabled]': "seconds() ? 'true' : null",
  '[attr.aria-describedby]': 'seconds() ? tip.id : null',
  '(mouseenter)': 'hovered.set(true)', '(mouseleave)': 'hovered.set(false)',
  '(focus)': 'focused.set(true)', '(blur)': 'focused.set(false)',
  '(keydown.escape)': 'dismiss()', '(document:pointerdown)': 'outside($event)',
}})
export class AccountRetryDirective {
  readonly accountRetry = input.required<AccountAction>();
  private readonly connection = inject(AccountConnection);
  private readonly button = inject(ElementRef<HTMLButtonElement>).nativeElement;
  readonly seconds = computed(() => this.connection.retrySeconds(this.accountRetry()));
  readonly hovered = signal(false);
  readonly focused = signal(false);
  private readonly touched = signal(false);
  readonly tip = document.createElement('span');

  constructor() {
    this.tip.id = 'account-retry-' + ++nextTip;
    this.tip.className = 'account-retry-hint';
    this.tip.setAttribute('role', 'tooltip');
    const onClick = (event: Event) => {
      if (!this.seconds() || !this.connection.retrySeconds(this.accountRetry())) return;
      event.preventDefault();
      event.stopImmediatePropagation();
      this.touched.set(true);
    };
    this.button.addEventListener('click', onClick, true);
    effect(() => {
      const seconds = this.seconds();
      if (!seconds) {
        this.tip.remove();
        this.touched.set(false);
        return;
      }
      this.tip.textContent = 'Too many account requests. Try again in ' + seconds + (seconds === 1 ? ' second.' : ' seconds.');
      const visible = this.hovered() || this.focused() || this.touched();
      this.tip.hidden = !visible;
      if (!this.tip.isConnected) document.body.append(this.tip);
      if (visible) this.positionTip();
    });
    inject(DestroyRef).onDestroy(() => {
      this.button.removeEventListener('click', onClick, true);
      this.tip.remove();
    });
  }

  dismiss() { this.hovered.set(false); this.focused.set(false); this.touched.set(false); }

  outside(event: Event) {
    if (!this.button.contains(event.target as Node)) this.touched.set(false);
  }

  private positionTip() {
    const rect = this.button.getBoundingClientRect();
    const gap = 6;
    this.tip.style.left = Math.max(gap, Math.min(rect.left, document.documentElement.clientWidth - this.tip.offsetWidth - gap)) + 'px';
    const below = rect.bottom + gap;
    this.tip.style.top = (below + this.tip.offsetHeight <= window.innerHeight ? below : Math.max(gap, rect.top - this.tip.offsetHeight - gap)) + 'px';
  }
}

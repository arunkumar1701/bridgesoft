import { Component, Input, Output, EventEmitter, forwardRef } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule, NG_VALUE_ACCESSOR, ControlValueAccessor } from '@angular/forms';

export type FieldType = 'text' | 'email' | 'password' | 'number' | 'tel' | 'textarea' | 'select' | 'checkbox' | 'date';

export interface SelectOption {
  label: string;
  value: string | number;
}

@Component({
  selector: 'app-form-field',
  standalone: true,
  imports: [CommonModule, FormsModule],
  providers: [
    {
      provide: NG_VALUE_ACCESSOR,
      useExisting: forwardRef(() => FormFieldComponent),
      multi: true
    }
  ],
  template: `
    <div [class]="'space-y-1.5 ' + className">
      <!-- Label -->
      <label *ngIf="label" [for]="name"
        class="block text-xs font-bold text-gray-500 uppercase tracking-widest">
        {{ label }}
        <span *ngIf="required" class="text-red-500 ml-0.5">*</span>
      </label>

      <!-- Textarea -->
      <textarea *ngIf="type === 'textarea'"
        [id]="name" [name]="name"
        [placeholder]="placeholder" [disabled]="disabled" [required]="required"
        [ngModel]="innerValue" (ngModelChange)="onValueChange($event)"
        rows="3"
        [class]="baseInputClass + (error ? errorBorderClass : normalBorderClass)">
      </textarea>

      <!-- Select -->
      <select *ngIf="type === 'select'"
        [id]="name" [name]="name"
        [disabled]="disabled" [required]="required"
        [ngModel]="innerValue" (ngModelChange)="onValueChange($event)"
        [class]="baseInputClass + (error ? errorBorderClass : normalBorderClass)">
        <option value="" disabled>{{ placeholder || 'Select an option' }}</option>
        <option *ngFor="let opt of options" [value]="opt.value">{{ opt.label }}</option>
      </select>

      <!-- Checkbox -->
      <div *ngIf="type === 'checkbox'" class="flex items-center gap-3">
        <input type="checkbox" [id]="name" [name]="name"
          [disabled]="disabled" [required]="required"
          [ngModel]="innerValue" (ngModelChange)="onValueChange($event)"
          class="w-4 h-4 rounded border-gray-300 text-black focus:ring-black cursor-pointer">
        <span class="text-sm text-gray-700">{{ placeholder }}</span>
      </div>

      <!-- All other input types -->
      <input *ngIf="type !== 'textarea' && type !== 'select' && type !== 'checkbox'"
        [id]="name" [name]="name" [type]="type"
        [placeholder]="placeholder" [disabled]="disabled" [required]="required"
        [ngModel]="innerValue" (ngModelChange)="onValueChange($event)"
        [class]="baseInputClass + (error ? errorBorderClass : normalBorderClass)">

      <!-- Error message -->
      <p *ngIf="error" class="text-xs text-red-500 font-medium mt-1 flex items-center gap-1">
        <svg class="w-3 h-3 shrink-0" fill="currentColor" viewBox="0 0 20 20">
          <path fill-rule="evenodd" d="M18 10a8 8 0 11-16 0 8 8 0 0116 0zm-7 4a1 1 0 11-2 0 1 1 0 012 0zm-1-9a1 1 0 00-1 1v4a1 1 0 102 0V6a1 1 0 00-1-1z" clip-rule="evenodd" />
        </svg>
        {{ error }}
      </p>
    </div>
  `
})
export class FormFieldComponent implements ControlValueAccessor {
  @Input() label = '';
  @Input() type: FieldType = 'text';
  @Input() name = '';
  @Input() value: any = '';
  @Input() placeholder = '';
  @Input() required = false;
  @Input() disabled = false;
  @Input() error = '';
  @Input() options: SelectOption[] = [];
  @Input() className = '';

  @Output() valueChange = new EventEmitter<any>();

  innerValue: any = '';

  readonly baseInputClass = 'w-full bg-gray-50 rounded-xl py-3 px-4 text-sm transition-all outline-none focus:ring-2 disabled:opacity-50 disabled:cursor-not-allowed ';
  readonly normalBorderClass = 'border border-gray-200 focus:ring-black/10 focus:border-black/30';
  readonly errorBorderClass = 'border border-red-300 focus:ring-red-200 focus:border-red-400';

  // ControlValueAccessor
  private onChange: (val: any) => void = () => {};
  private onTouched: () => void = () => {};

  writeValue(val: any): void { this.innerValue = val ?? ''; }
  registerOnChange(fn: any): void { this.onChange = fn; }
  registerOnTouched(fn: any): void { this.onTouched = fn; }
  setDisabledState(isDisabled: boolean): void { this.disabled = isDisabled; }

  onValueChange(val: any) {
    this.innerValue = val;
    this.onChange(val);
    this.onTouched();
    this.valueChange.emit(val);
  }
}

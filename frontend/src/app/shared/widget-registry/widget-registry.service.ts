import { Injectable } from '@angular/core';

export type WidgetSize = 'small' | 'medium' | 'large' | 'wide';

export interface WidgetConfig {
  /** Unique identifier — must be stable across sessions */
  id: string;
  /** Display title shown in header and library */
  title: string;
  /** SVG path for the icon */
  icon: string;
  /** Default size when first added */
  defaultSize: WidgetSize;
  /** Roles that can see this widget. Empty = all roles */
  allowedRoles: string[];
  /** Optional description shown in the widget library */
  description: string;
  /** Widget category for grouping in the library */
  category: 'stats' | 'activity' | 'tools' | 'charts' | 'ai';
  /** Col-span classes per size */
  colSpan: Record<WidgetSize, string>;
}

/** Grid column-span map for CSS Grid */
export const SIZE_COL_SPAN: Record<WidgetSize, string> = {
  small:  'col-span-1',
  medium: 'col-span-2',
  large:  'col-span-3',
  wide:   'col-span-4',
};

/** All available widgets — add new entries here to extend the system */
export const WIDGET_REGISTRY: WidgetConfig[] = [
  {
    id: 'welcome',
    title: 'Welcome Banner',
    icon: 'M3 12l2-2m0 0l7-7 7 7M5 10v10a1 1 0 001 1h3m10-11l2 2m-2-2v10a1 1 0 01-1 1h-3m-6 0a1 1 0 001-1v-4a1 1 0 011-1h2a1 1 0 011 1v4a1 1 0 001 1m-6 0h6',
    defaultSize: 'wide',
    allowedRoles: [],
    description: 'Personalized greeting and quick overview stats.',
    category: 'stats',
    colSpan: { small: 'col-span-1', medium: 'col-span-2', large: 'col-span-3', wide: 'col-span-4' },
  },
  {
    id: 'user-stats',
    title: 'User Statistics',
    icon: 'M12 4.354a4 4 0 110 5.292M15 21H3v-1a6 6 0 0112 0v1zm0 0h6v-1a6 6 0 00-9-5.197M13 7a4 4 0 11-8 0 4 4 0 018 0z',
    defaultSize: 'medium',
    allowedRoles: ['ADMIN', 'MODERATOR'],
    description: 'Total users, active sessions, and growth metrics.',
    category: 'stats',
    colSpan: { small: 'col-span-1', medium: 'col-span-2', large: 'col-span-3', wide: 'col-span-4' },
  },
  {
    id: 'api-load',
    title: 'API System Load',
    icon: 'M13 10V3L4 14h7v7l9-11h-7z',
    defaultSize: 'small',
    allowedRoles: ['ADMIN'],
    description: 'Real-time API request load and system health.',
    category: 'charts',
    colSpan: { small: 'col-span-1', medium: 'col-span-2', large: 'col-span-3', wide: 'col-span-4' },
  },
  {
    id: 'recent-activity',
    title: 'Recent Activity',
    icon: 'M9 5H7a2 2 0 00-2 2v12a2 2 0 002 2h10a2 2 0 002-2V7a2 2 0 00-2-2h-2M9 5a2 2 0 002 2h2a2 2 0 002-2M9 5a2 2 0 012-2h2a2 2 0 012 2m-3 7h3m-3 4h3m-6-4h.01M9 16h.01',
    defaultSize: 'large',
    allowedRoles: [],
    description: 'Log of recent actions and events for this account.',
    category: 'activity',
    colSpan: { small: 'col-span-1', medium: 'col-span-2', large: 'col-span-3', wide: 'col-span-4' },
  },
  {
    id: 'role-distribution',
    title: 'Role Distribution',
    icon: 'M9 19v-6a2 2 0 00-2-2H5a2 2 0 00-2 2v6a2 2 0 002 2h2a2 2 0 002-2zm0 0V9a2 2 0 012-2h2a2 2 0 012 2v10m-6 0a2 2 0 002 2h2a2 2 0 002-2m0 0V5a2 2 0 012-2h2a2 2 0 012 2v14a2 2 0 01-2 2h-2a2 2 0 01-2-2z',
    defaultSize: 'small',
    allowedRoles: ['ADMIN', 'MODERATOR'],
    description: 'Visual breakdown of user roles in the system.',
    category: 'charts',
    colSpan: { small: 'col-span-1', medium: 'col-span-2', large: 'col-span-3', wide: 'col-span-4' },
  },
  {
    id: 'quick-actions',
    title: 'Quick Actions',
    icon: 'M13 10V3L4 14h7v7l9-11h-7z',
    defaultSize: 'medium',
    allowedRoles: [],
    description: 'Shortcuts to frequently used actions and pages.',
    category: 'tools',
    colSpan: { small: 'col-span-1', medium: 'col-span-2', large: 'col-span-3', wide: 'col-span-4' },
  },
  {
    id: 'notifications',
    title: 'Notifications',
    icon: 'M15 17h5l-1.405-1.405A2.032 2.032 0 0118 14.158V11a6.002 6.002 0 00-4-5.659V5a2 2 0 10-4 0v.341C7.67 6.165 6 8.388 6 11v3.159c0 .538-.214 1.055-.595 1.436L4 17h5m6 0v1a3 3 0 11-6 0v-1m6 0H9',
    defaultSize: 'medium',
    allowedRoles: [],
    description: 'Latest system notifications and alerts.',
    category: 'activity',
    colSpan: { small: 'col-span-1', medium: 'col-span-2', large: 'col-span-3', wide: 'col-span-4' },
  },
  {
    id: 'system-health',
    title: 'System Health',
    icon: 'M9 12l2 2 4-4m6 2a9 9 0 11-18 0 9 9 0 0118 0z',
    defaultSize: 'small',
    allowedRoles: ['ADMIN'],
    description: 'Backend health status and uptime indicators.',
    category: 'stats',
    colSpan: { small: 'col-span-1', medium: 'col-span-2', large: 'col-span-3', wide: 'col-span-4' },
  },
];

@Injectable({ providedIn: 'root' })
export class WidgetRegistryService {

  /** Get all widgets, filtered by user role */
  getAvailableWidgets(userRole: string): WidgetConfig[] {
    return WIDGET_REGISTRY.filter(w =>
      w.allowedRoles.length === 0 || w.allowedRoles.includes(userRole)
    );
  }

  getWidget(id: string): WidgetConfig | undefined {
    return WIDGET_REGISTRY.find(w => w.id === id);
  }

  getDefaultLayout(userRole: string): WidgetPlacement[] {
    const isAdmin = userRole === 'ADMIN';
    const isMod   = userRole === 'MODERATOR';
    const base: WidgetPlacement[] = [
      { widgetId: 'welcome',           size: 'wide',   order: 0, visible: true },
      { widgetId: 'recent-activity',   size: 'large',  order: 1, visible: true },
      { widgetId: 'notifications',     size: 'medium', order: 2, visible: true },
      { widgetId: 'quick-actions',     size: 'medium', order: 3, visible: true },
    ];
    if (isAdmin || isMod) {
      base.push(
        { widgetId: 'user-stats',        size: 'medium', order: 4, visible: true },
        { widgetId: 'role-distribution', size: 'small',  order: 5, visible: true },
      );
    }
    if (isAdmin) {
      base.push(
        { widgetId: 'api-load',          size: 'small',  order: 6, visible: true },
        { widgetId: 'system-health',     size: 'small',  order: 7, visible: true },
      );
    }
    return base;
  }
}

/** Placement config stored per-user in the backend */
export interface WidgetPlacement {
  widgetId: string;
  size: WidgetSize;
  order: number;
  visible: boolean;
  /** Optional per-instance custom settings */
  settings?: Record<string, any>;
}

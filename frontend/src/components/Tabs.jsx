import * as TabsPrimitive from '@radix-ui/react-tabs'
import { cn } from '../lib/cn.js'

export function Tabs(props) {
  return <TabsPrimitive.Root {...props} />
}

export function TabsList({ className = '', ...props }) {
  return (
    <TabsPrimitive.List
      className={cn('inline-flex flex-wrap gap-1 rounded-control border border-border bg-surface-nav p-1', className)}
      {...props}
    />
  )
}

export function TabsTrigger({ className = '', ...props }) {
  return (
    <TabsPrimitive.Trigger
      className={cn(
        'inline-flex min-h-11 items-center justify-center rounded-nav px-3.5 py-2 text-body font-semibold text-text-muted hover:bg-surface-hover hover:text-text data-[state=active]:bg-purple data-[state=active]:text-text data-[state=active]:shadow-[inset_3px_0_0_0_var(--cyan)]',
        className,
      )}
      {...props}
    />
  )
}

export function TabsContent({ className = '', ...props }) {
  return <TabsPrimitive.Content className={cn('mt-4 text-body text-text', className)} {...props} />
}

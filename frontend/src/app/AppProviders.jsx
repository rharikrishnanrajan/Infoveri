import { QueryClientProvider } from '@tanstack/react-query'
import { ToastProvider } from '../components/Toast.jsx'
import { queryClient } from './queryClient.js'

export function AppProviders({ children }) {
  return (
    <QueryClientProvider client={queryClient}>
      <ToastProvider>{children}</ToastProvider>
    </QueryClientProvider>
  )
}

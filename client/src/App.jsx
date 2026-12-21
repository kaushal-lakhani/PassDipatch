import { useCallback, useEffect, useState } from 'react'
import {
  Send,
  Truck,
  Building2,
  SlidersHorizontal,
  Package,
  LogOut,
  ShieldCheck,
  KeyRound,
  RefreshCw,
  Loader2
} from 'lucide-react'
import { initKeycloak, login, logout, getUserInfo } from './auth/keycloak'
import { Button } from './components/ui/Button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from './components/ui/Card'
import { Badge } from './components/ui/Badge'
import { ToastContainer } from './components/ui/ToastContainer'
import DispatchersTab from './components/DispatchersTab'
import BanksTab from './components/BanksTab'
import RulesTab from './components/RulesTab'
import ProductsTab from './components/ProductsTab'
import OrdersTab from './components/OrdersTab'

const NAV_ITEMS = [
  { id: 'orders', label: 'Dispatch Orders', icon: Send, subtitle: 'Create, route, track & cancel shipments' },
  { id: 'banks', label: 'Banks & API Keys', icon: Building2, subtitle: 'Partner banks & single-active key rotation' },
  { id: 'dispatchers', label: 'Dispatchers', icon: Truck, subtitle: 'Courier partners, costs & state coverage' },
  { id: 'rules', label: 'Rule Engine', icon: SlidersHorizontal, subtitle: 'Default & bank-specific routing priorities' },
  { id: 'products', label: 'Products & Stock', icon: Package, subtitle: 'Passbooks, cards & inventory levels' }
]

export default function App() {
  const [authState, setAuthState] = useState({ loading: true, authenticated: false, error: null, user: null })
  const [activeTab, setActiveTab] = useState('orders')
  const [toasts, setToasts] = useState([])

  useEffect(() => {
    initKeycloak()
      .then((authenticated) => {
        setAuthState({
          loading: false,
          authenticated,
          error: null,
          user: authenticated ? getUserInfo() : null
        })
      })
      .catch((err) => {
        setAuthState({
          loading: false,
          authenticated: false,
          error: err?.message || 'Unable to connect to Keycloak server',
          user: null
        })
      })
  }, [])

  const dismissToast = useCallback((id) => {
    setToasts((prev) => prev.filter((t) => t.id !== id))
  }, [])

  const notify = useCallback((type, message) => {
    const id = `${Date.now()}-${Math.random().toString(36).slice(2, 7)}`
    setToasts((prev) => [...prev.slice(-3), { id, type, message }])
    setTimeout(() => {
      setToasts((prev) => prev.filter((t) => t.id !== id))
    }, 5000)
  }, [])

  if (authState.loading) {
    return (
      <div className="min-h-screen flex flex-col items-center justify-center bg-slate-50 text-slate-600 gap-3">
        <Loader2 className="h-6 w-6 animate-spin text-slate-900" />
        <span className="text-sm font-medium">Verifying Keycloak session...</span>
      </div>
    )
  }

  if (!authState.authenticated) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-slate-50 p-4 relative overflow-hidden">
        <div
          className="pointer-events-none absolute inset-0 opacity-[0.35]"
          style={{
            backgroundImage: 'radial-gradient(#cbd5e1 1px, transparent 1px)',
            backgroundSize: '24px 24px'
          }}
        />
        <Card className="w-full max-w-md relative z-10 shadow-lg">
          <CardHeader className="pb-4">
            <div className="flex items-center gap-3">
              <div className="h-10 w-10 rounded-xl bg-slate-900 text-white flex items-center justify-center font-bold text-sm tracking-tight shadow-xs">
                PD
              </div>
              <div>
                <CardTitle className="text-base">PassDispatch Operations</CardTitle>
                <CardDescription>Enterprise Dispatch & Routing Console</CardDescription>
              </div>
            </div>
          </CardHeader>
          <CardContent className="space-y-4">
            {authState.error ? (
              <div className="rounded-lg border border-rose-200 bg-rose-50 p-3.5 text-xs text-rose-800 space-y-1.5">
                <div className="font-semibold">Keycloak Connection Failed</div>
                <div className="text-rose-700 leading-relaxed">{authState.error}</div>
              </div>
            ) : (
              <div className="flex items-start gap-2.5 rounded-lg border border-slate-200 bg-slate-50/80 p-3.5 text-xs text-slate-600 leading-relaxed">
                <ShieldCheck className="h-4 w-4 shrink-0 mt-0.5 text-slate-900" />
                <span>
                  Sign in with your organization&apos;s Keycloak SSO credentials to manage Dispatch Orders, Partner Banks, Couriers, Routing Rules, and Inventory.
                </span>
              </div>
            )}

            <div className="flex flex-col gap-2">
              <Button className="w-full" onClick={() => login()}>
                <KeyRound className="h-4 w-4" />
                Sign In with Keycloak
              </Button>
              {authState.error && (
                <Button variant="outline" className="w-full" onClick={() => window.location.reload()}>
                  <RefreshCw className="h-4 w-4" />
                  Retry Connection
                </Button>
              )}
            </div>
          </CardContent>
        </Card>
      </div>
    )
  }

  const currentNav = NAV_ITEMS.find((n) => n.id === activeTab) || NAV_ITEMS[0]
  const displayRole = authState.user?.roles?.find((r) => !r.startsWith('default-') && r !== 'offline_access' && r !== 'uma_authorization') || 'Operator'

  return (
    <div className="min-h-screen flex flex-col md:flex-row bg-slate-50 text-slate-900">
      <aside className="w-full md:w-64 shrink-0 border-b md:border-b-0 md:border-r border-slate-200 bg-white flex flex-col justify-between md:sticky md:top-0 md:h-screen">
        <div>
          <div className="flex items-center justify-between px-5 h-16 border-b border-slate-100">
            <div className="flex items-center gap-2.5">
              <div className="h-8 w-8 rounded-lg bg-slate-900 text-white flex items-center justify-center font-bold text-xs tracking-tight shadow-xs">
                PD
              </div>
              <div>
                <div className="text-sm font-semibold tracking-tight text-slate-900">PassDispatch</div>
                <div className="text-[11px] text-slate-500">Operations Console</div>
              </div>
            </div>
            <Badge variant="success" dot className="md:hidden text-[10px]">Live</Badge>
          </div>

          <div className="px-3 pt-4 pb-2 hidden md:block">
            <div className="px-3 text-[10px] font-semibold uppercase tracking-wider text-slate-400">
              Workspace
            </div>
          </div>

          <nav className="p-3 md:pt-1 flex md:flex-col gap-1 overflow-x-auto">
            {NAV_ITEMS.map((item) => {
              const Icon = item.icon
              const active = activeTab === item.id
              return (
                <button
                  key={item.id}
                  onClick={() => setActiveTab(item.id)}
                  className={`flex items-center gap-2.5 rounded-lg px-3 py-2 text-sm font-medium transition-all whitespace-nowrap cursor-pointer ${
                    active
                      ? 'bg-slate-900 text-white shadow-xs'
                      : 'text-slate-600 hover:bg-slate-100 hover:text-slate-900'
                  }`}
                >
                  <Icon className={`h-4 w-4 shrink-0 ${active ? 'text-white' : 'text-slate-400'}`} />
                  {item.label}
                </button>
              )
            })}
          </nav>
        </div>

        <div className="hidden md:block border-t border-slate-100 p-4 space-y-3 bg-slate-50/50">
          <div className="flex items-center justify-between gap-2">
            <div className="min-w-0">
              <div className="text-xs font-semibold text-slate-900 truncate">{authState.user?.username}</div>
              <div className="text-[11px] text-slate-500 truncate">{authState.user?.email || 'Keycloak OIDC'}</div>
            </div>
            <Badge variant="outline" className="text-[10px] shrink-0">{displayRole}</Badge>
          </div>
          <Button variant="outline" size="sm" className="w-full" onClick={() => logout()}>
            <LogOut className="h-3.5 w-3.5" />
            Sign Out
          </Button>
        </div>
      </aside>

      <main className="flex-1 min-w-0 flex flex-col">
        <header className="h-16 border-b border-slate-200 bg-white/95 backdrop-blur-xs px-6 flex items-center justify-between sticky top-0 z-30">
          <div className="min-w-0">
            <h1 className="text-base font-semibold tracking-tight text-slate-900 truncate">{currentNav.label}</h1>
            <p className="hidden sm:block text-xs text-slate-500 truncate">{currentNav.subtitle}</p>
          </div>
          <div className="flex items-center gap-3">
            <Badge variant="success" dot className="hidden sm:inline-flex">API Connected</Badge>
            <Button variant="outline" size="sm" className="md:hidden" onClick={() => logout()}>
              <LogOut className="h-3.5 w-3.5" />
            </Button>
          </div>
        </header>

        <div className="max-w-7xl w-full mx-auto p-6 flex-1">
          {activeTab === 'orders' && <OrdersTab notify={notify} />}
          {activeTab === 'banks' && <BanksTab notify={notify} />}
          {activeTab === 'dispatchers' && <DispatchersTab notify={notify} />}
          {activeTab === 'rules' && <RulesTab notify={notify} />}
          {activeTab === 'products' && <ProductsTab notify={notify} />}
        </div>
      </main>

      <ToastContainer toasts={toasts} onDismiss={dismissToast} />
    </div>
  )
}

import { useEffect, useState } from 'react'
import {
  Send,
  Truck,
  Building2,
  SlidersHorizontal,
  Package,
  CheckCircle2,
  AlertCircle,
  X,
  LogOut,
  ShieldCheck,
  KeyRound
} from 'lucide-react'
import { initKeycloak, login, logout, getUserInfo } from './auth/keycloak'
import { Button } from './components/ui/Button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from './components/ui/Card'
import { Badge } from './components/ui/Badge'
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
  const [alert, setAlert] = useState(null)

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

  const notify = (type, message) => {
    setAlert({ type, message })
  }

  if (authState.loading) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-zinc-50 text-zinc-600 text-sm">
        Verifying Keycloak session...
      </div>
    )
  }

  if (!authState.authenticated) {
    return (
      <div className="min-h-screen flex items-center justify-center bg-zinc-50 p-4">
        <Card className="w-full max-w-md">
          <CardHeader>
            <div className="flex items-center gap-2.5 mb-2">
              <div className="h-8 w-8 rounded-lg bg-zinc-900 text-white flex items-center justify-center font-bold text-xs">
                PD
              </div>
              <div>
                <CardTitle className="text-base">PassDispatch Console</CardTitle>
                <CardDescription>Keycloak OAuth2 / OIDC Authentication</CardDescription>
              </div>
            </div>
          </CardHeader>
          <CardContent className="space-y-4">
            {authState.error ? (
              <div className="rounded-lg border border-red-200 bg-red-50 p-3 text-xs text-red-800 space-y-1">
                <div className="font-semibold">Keycloak Connection Failed</div>
                <div>{authState.error}</div>
              </div>
            ) : (
              <div className="flex items-start gap-2.5 rounded-lg border border-zinc-200 bg-zinc-50 p-3 text-xs text-zinc-600">
                <ShieldCheck className="h-4 w-4 shrink-0 mt-0.5 text-zinc-900" />
                <span>Sign in with your Keycloak account to access Dispatch Orders, Banks, Dispatchers, Rules, and Stock.</span>
              </div>
            )}

            <Button className="w-full" onClick={() => login()}>
              <KeyRound className="h-4 w-4" />
              Sign In with Keycloak
            </Button>
          </CardContent>
        </Card>
      </div>
    )
  }

  const currentNav = NAV_ITEMS.find((n) => n.id === activeTab) || NAV_ITEMS[0]

  return (
    <div className="min-h-screen flex flex-col md:flex-row bg-zinc-50 text-zinc-950">
      <aside className="w-full md:w-64 shrink-0 border-b md:border-b-0 md:border-r border-zinc-200 bg-white flex flex-col justify-between">
        <div>
          <div className="flex items-center gap-2.5 px-5 h-14 border-b border-zinc-200">
            <div className="h-7 w-7 rounded-lg bg-zinc-900 text-white flex items-center justify-center font-bold text-xs tracking-tight">
              PD
            </div>
            <div>
              <div className="text-sm font-semibold tracking-tight text-zinc-900">PassDispatch</div>
              <div className="text-[11px] text-zinc-500">Operations Console</div>
            </div>
          </div>

          <nav className="p-3 flex md:flex-col gap-1 overflow-x-auto">
            {NAV_ITEMS.map((item) => {
              const Icon = item.icon
              const active = activeTab === item.id
              return (
                <button
                  key={item.id}
                  onClick={() => setActiveTab(item.id)}
                  className={`flex items-center gap-2.5 rounded-lg px-3 py-2 text-sm font-medium transition-colors whitespace-nowrap cursor-pointer ${
                    active
                      ? 'bg-zinc-900 text-white shadow-xs'
                      : 'text-zinc-600 hover:bg-zinc-100 hover:text-zinc-900'
                  }`}
                >
                  <Icon className={`h-4 w-4 shrink-0 ${active ? 'text-white' : 'text-zinc-400'}`} />
                  {item.label}
                </button>
              )
            })}
          </nav>
        </div>

        <div className="hidden md:block border-t border-zinc-200 p-4 space-y-3">
          <div className="flex items-center justify-between">
            <div className="min-w-0">
              <div className="text-xs font-semibold text-zinc-900 truncate">{authState.user?.username}</div>
              <div className="text-[11px] text-zinc-500 truncate">{authState.user?.email || 'Keycloak OIDC'}</div>
            </div>
            <Badge variant="outline" className="text-[10px]">SSO</Badge>
          </div>
          <Button variant="outline" size="sm" className="w-full" onClick={() => logout()}>
            <LogOut className="h-3.5 w-3.5" />
            Sign Out
          </Button>
        </div>
      </aside>

      <main className="flex-1 min-w-0">
        <header className="h-14 border-b border-zinc-200 bg-white px-6 flex items-center justify-between">
          <div>
            <h1 className="text-base font-semibold tracking-tight text-zinc-900">{currentNav.label}</h1>
          </div>
          <div className="flex items-center gap-3">
            <span className="hidden sm:inline-block text-xs text-zinc-500">{currentNav.subtitle}</span>
            <Button variant="outline" size="sm" className="md:hidden" onClick={() => logout()}>
              <LogOut className="h-3.5 w-3.5" />
            </Button>
          </div>
        </header>

        <div className="max-w-7xl mx-auto p-6 space-y-6">
          {alert && (
            <div
              className={`flex items-center justify-between rounded-lg border px-4 py-3 text-sm ${
                alert.type === 'error'
                  ? 'border-red-200 bg-red-50 text-red-800'
                  : 'border-emerald-200 bg-emerald-50 text-emerald-800'
              }`}
            >
              <div className="flex items-center gap-2.5">
                {alert.type === 'error' ? (
                  <AlertCircle className="h-4 w-4 shrink-0" />
                ) : (
                  <CheckCircle2 className="h-4 w-4 shrink-0" />
                )}
                <span>{alert.message}</span>
              </div>
              <button
                onClick={() => setAlert(null)}
                className="rounded p-1 hover:bg-black/5 cursor-pointer"
                aria-label="Dismiss notification"
              >
                <X className="h-4 w-4" />
              </button>
            </div>
          )}

          {activeTab === 'orders' && <OrdersTab notify={notify} />}
          {activeTab === 'banks' && <BanksTab notify={notify} />}
          {activeTab === 'dispatchers' && <DispatchersTab notify={notify} />}
          {activeTab === 'rules' && <RulesTab notify={notify} />}
          {activeTab === 'products' && <ProductsTab notify={notify} />}
        </div>
      </main>
    </div>
  )
}

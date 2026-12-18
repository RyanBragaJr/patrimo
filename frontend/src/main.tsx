import '@fontsource/barlow/latin-400.css'
import '@fontsource/barlow/latin-500.css'
import '@fontsource/barlow/latin-600.css'
import '@fontsource/barlow-condensed/latin-600.css'
import '@fontsource/barlow-condensed/latin-700.css'
import '@fontsource/red-hat-mono/latin-500.css'
import './tokens.css'
import { QueryClientProvider } from '@tanstack/react-query'
import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { createBrowserRouter } from 'react-router'
import { RouterProvider } from 'react-router/dom'
import { criarCliente, rotas } from './app.tsx'

createRoot(document.getElementById('raiz')!).render(
  <StrictMode>
    <QueryClientProvider client={criarCliente()}>
      <RouterProvider router={createBrowserRouter(rotas)} />
    </QueryClientProvider>
  </StrictMode>,
)

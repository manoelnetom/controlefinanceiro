import { BrowserRouter, Navigate, Route, Routes } from 'react-router'
import { Layout } from './components/Layout'
import { CategoriaFormPage } from './pages/CategoriaFormPage'
import { CategoriasPage } from './pages/CategoriasPage'
import { DashboardPage } from './pages/DashboardPage'
import { MovimentacaoFormPage } from './pages/MovimentacaoFormPage'
import { MovimentacoesPage } from './pages/MovimentacoesPage'
import { NaoEncontradaPage } from './pages/NaoEncontradaPage'
import { RelatoriosPage } from './pages/RelatoriosPage'

export default function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route element={<Layout />}>
          <Route index element={<Navigate to="/dashboard" replace />} />
          <Route path="dashboard" element={<DashboardPage />} />
          <Route path="movimentacoes" element={<MovimentacoesPage />} />
          <Route path="movimentacoes/nova" element={<MovimentacaoFormPage />} />
          <Route path="movimentacoes/:id/editar" element={<MovimentacaoFormPage />} />
          <Route path="categorias" element={<CategoriasPage />} />
          <Route path="categorias/nova" element={<CategoriaFormPage />} />
          <Route path="categorias/:id/editar" element={<CategoriaFormPage />} />
          <Route path="relatorios" element={<RelatoriosPage />} />
          <Route path="*" element={<NaoEncontradaPage />} />
        </Route>
      </Routes>
    </BrowserRouter>
  )
}

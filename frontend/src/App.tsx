import { BrowserRouter, Navigate, Route, Routes } from 'react-router'
import { Layout } from './components/Layout'
import { CategoriaFormPage } from './pages/CategoriaFormPage'
import { CategoriasPage } from './pages/CategoriasPage'
import { NaoEncontradaPage } from './pages/NaoEncontradaPage'

export default function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route element={<Layout />}>
          <Route index element={<Navigate to="/categorias" replace />} />
          <Route path="categorias" element={<CategoriasPage />} />
          <Route path="categorias/nova" element={<CategoriaFormPage />} />
          <Route path="categorias/:id/editar" element={<CategoriaFormPage />} />
          <Route path="*" element={<NaoEncontradaPage />} />
        </Route>
      </Routes>
    </BrowserRouter>
  )
}

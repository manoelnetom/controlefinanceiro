import { Link, NavLink, Outlet } from 'react-router'

export function Layout() {
  return (
    <>
      <header className="cabecalho">
        <Link to="/dashboard" className="marca">
          Meu Controle Financeiro
        </Link>
        <nav className="navegacao" aria-label="Navegação principal">
          <NavLink to="/dashboard">Dashboard</NavLink>
          <NavLink to="/movimentacoes">Movimentações</NavLink>
          <NavLink to="/categorias">Categorias</NavLink>
          <NavLink to="/relatorios">Relatórios</NavLink>
        </nav>
      </header>
      <main className="conteudo">
        <Outlet />
      </main>
    </>
  )
}

import { Link, Outlet } from 'react-router'

export function Layout() {
  return (
    <>
      <header className="cabecalho">
        <Link to="/categorias" className="marca">
          Meu Controle Financeiro
        </Link>
      </header>
      <main className="conteudo">
        <Outlet />
      </main>
    </>
  )
}

import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import { abrir, apiFalsa, COLABORADOR, semViolacoes } from '../teste/apoio.tsx'

async function preencher(atual: string, nova: string, repetida: string) {
  const usuario = userEvent.setup()
  await usuario.type(await screen.findByLabelText('Senha atual'), atual)
  await usuario.type(screen.getByLabelText(/^Senha nova/), nova)
  await usuario.type(screen.getByLabelText('Repita a senha nova'), repetida)
  await usuario.click(screen.getByRole('button', { name: 'Trocar a senha' }))
}

describe('Minha conta', () => {
  it('com as senhas novas diferentes, aponta o campo e não chama a API', async () => {
    const pedidos = apiFalsa({ 'GET /api/eu': { corpo: COLABORADOR } })
    abrir('/minha-conta')

    await preencher('senha-de-teste-antiga', 'frase longa de teste', 'frase longa do teste')

    expect(await screen.findByText('As duas senhas novas estão diferentes.')).toBeInTheDocument()
    expect(screen.getByLabelText('Repita a senha nova')).toHaveFocus()
    expect(pedidos.some((p) => p.metodo === 'PUT')).toBe(false)
    await semViolacoes()
  })

  it('troca a senha como foi digitada, com os espaços, e limpa os campos', async () => {
    const pedidos = apiFalsa({ 'GET /api/eu': { corpo: COLABORADOR }, 'PUT /api/eu/senha': { status: 204 } })
    abrir('/minha-conta')

    await preencher('senha-de-teste-antiga', ' frase longa de teste ', ' frase longa de teste ')

    expect(await screen.findByText('Senha trocada. Na próxima vez, entre com a nova.')).toHaveFocus()
    expect(screen.getByLabelText('Senha atual')).toHaveValue('')
    expect(JSON.parse(pedidos.find((p) => p.metodo === 'PUT')?.corpo ?? '')).toEqual({
      senhaAtual: 'senha-de-teste-antiga',
      novaSenha: ' frase longa de teste ',
    })
  })
})

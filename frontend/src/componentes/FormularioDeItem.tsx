import { useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { api, type Ativo, type Categoria } from '../api.ts'
import { hojeNoCampo, texto } from '../formato.ts'
import Campo from './Campo.tsx'
import Formulario from './Formulario.tsx'
import css from './FormularioDeItem.module.css'

/** O cadastro de um item. Com o ativo, é a edição dele: os mesmos campos, já preenchidos. */
export default function FormularioDeItem({
  ativo,
  aoConcluir,
  aoCancelar,
}: {
  ativo?: Ativo
  aoConcluir: (ativo: Ativo) => void
  aoCancelar: () => void
}) {
  const categorias = useQuery({ queryKey: ['categorias'], queryFn: () => api<Categoria[]>('/api/categorias'), staleTime: Infinity })
  const [categoriaId, setCategoriaId] = useState(String(ativo?.categoria.id ?? ''))
  const exigePlaca = categorias.data?.find((c) => String(c.id) === categoriaId)?.exigePlaca ?? false

  return (
    <Formulario
      titulo={ativo ? `Editar o ${ativo.codigo}` : 'Cadastrar item'}
      acao={ativo ? 'Salvar' : 'Cadastrar'}
      fazendo={ativo ? 'Salvando…' : 'Cadastrando…'}
      aoCancelar={aoCancelar}
      aoConcluir={aoConcluir}
      enviar={(dados) => {
        const valor = texto(dados, 'valorAquisicao')
        return api<Ativo>(ativo ? `/api/ativos/${ativo.id}` : '/api/ativos', {
          method: ativo ? 'PUT' : 'POST',
          json: {
            nome: texto(dados, 'nome'),
            categoriaId: categoriaId ? Number(categoriaId) : null,
            marca: texto(dados, 'marca'),
            modelo: texto(dados, 'modelo'),
            numeroSerie: texto(dados, 'numeroSerie'),
            placa: texto(dados, 'placa'),
            dataAquisicao: texto(dados, 'dataAquisicao'),
            valorAquisicao: valor === null ? null : Number(valor),
            localizacao: texto(dados, 'localizacao'),
            reservavel: dados.get('reservavel') === 'on',
          },
        })
      }}
    >
      {(erros) => (
        <>
          <Campo id="nome" rotulo="Nome" erro={erros.nome}>
            {(ligacao) => <input {...ligacao} required maxLength={120} autoFocus defaultValue={ativo?.nome} />}
          </Campo>
          <Campo id="categoriaId" rotulo="Categoria" erro={erros.categoriaId ?? categorias.error?.message}>
            {(ligacao) => (
              <select {...ligacao} required value={categoriaId} onChange={(evento) => setCategoriaId(evento.target.value)}>
                <option value="">Escolha a categoria</option>
                {categorias.data?.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.nome}
                  </option>
                ))}
              </select>
            )}
          </Campo>
          {exigePlaca && (
            <Campo id="placa" rotulo="Placa" erro={erros.placa}>
              {(ligacao) => (
                <input {...ligacao} required maxLength={8} className="codigo" placeholder="ABC1D23" defaultValue={ativo?.placa ?? ''} />
              )}
            </Campo>
          )}
          <Campo id="dataAquisicao" rotulo="Data da compra" erro={erros.dataAquisicao}>
            {(ligacao) => <input {...ligacao} type="date" required max={hojeNoCampo()} defaultValue={ativo?.dataAquisicao} />}
          </Campo>
          <Campo id="valorAquisicao" rotulo="Valor pago (R$)" erro={erros.valorAquisicao}>
            {(ligacao) => (
              <input {...ligacao} type="number" required min={0} step="0.01" inputMode="decimal" defaultValue={ativo?.valorAquisicao} />
            )}
          </Campo>
          <Campo id="localizacao" rotulo="Local (opcional)" erro={erros.localizacao}>
            {(ligacao) => <input {...ligacao} maxLength={120} defaultValue={ativo?.localizacao ?? ''} />}
          </Campo>
          <Campo id="marca" rotulo="Marca (opcional)" erro={erros.marca}>
            {(ligacao) => <input {...ligacao} maxLength={60} defaultValue={ativo?.marca ?? ''} />}
          </Campo>
          <Campo id="modelo" rotulo="Modelo (opcional)" erro={erros.modelo}>
            {(ligacao) => <input {...ligacao} maxLength={60} defaultValue={ativo?.modelo ?? ''} />}
          </Campo>
          <Campo id="numeroSerie" rotulo="Número de série (opcional)" erro={erros.numeroSerie}>
            {(ligacao) => <input {...ligacao} maxLength={80} className="codigo" defaultValue={ativo?.numeroSerie ?? ''} />}
          </Campo>
          <label className={css.marcar}>
            <input type="checkbox" name="reservavel" defaultChecked={ativo?.reservavel ?? true} /> Aberto para reserva dos colaboradores
          </label>
        </>
      )}
    </Formulario>
  )
}

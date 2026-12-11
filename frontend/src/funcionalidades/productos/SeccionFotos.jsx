import { useRef, useState } from 'react';
import { cargarFoto, eliminarFoto } from './productosApi.js';

// Igual que en el backend. Se controla también acá para avisar antes de enviar un archivo grande.
const TAMANO_MAXIMO = 5 * 1024 * 1024;
const TIPOS_ADMITIDOS = ['image/jpeg', 'image/png', 'image/webp'];

/**
 * Fotos de la prenda agrupadas por color, y el formulario para cargar una nueva. Las fotos de un color
 * se comparten entre todos sus talles y se pueden cargar antes de crear sus variantes.
 */
export function SeccionFotos({ producto, onCambio }) {
  const grupos = agruparPorColor(producto.fotos);
  const colores = coloresDeLaPrenda(producto);

  return (
    <section aria-labelledby="titulo-fotos">
      <h2 id="titulo-fotos">Fotos</h2>
      {grupos.length === 0 && <p>Todavía no tiene fotos.</p>}
      {grupos.map(({ color, fotos }) => (
        <GrupoFotos key={color} color={color} fotos={fotos} onCambio={onCambio} />
      ))}
      <FormularioFoto productoId={producto.id} colores={colores} onCargada={onCambio} />
    </section>
  );
}

// El error de una eliminación se muestra debajo de las fotos del color: dentro de la miniatura no entra.
function GrupoFotos({ color, fotos, onCambio }) {
  const [error, setError] = useState(null);

  return (
    <div className="grupo-color">
      <h3>{color}</h3>
      <ul className="galeria" aria-label={`Fotos de color ${color}`}>
        {fotos.map((foto, indice) => (
          <FotoCargada key={foto.id} foto={foto} descripcion={`Foto ${indice + 1} de color ${color}`}
            onCambio={onCambio} onError={setError} />
        ))}
      </ul>
      {error && <p role="alert">{error}</p>}
    </div>
  );
}

function FotoCargada({ foto, descripcion, onCambio, onError }) {
  const [confirmando, setConfirmando] = useState(false);
  const [eliminando, setEliminando] = useState(false);

  async function confirmarEliminacion() {
    setEliminando(true);
    onError(null);
    try {
      await eliminarFoto(foto.id);
      await onCambio();
    } catch (e) {
      onError(e.message);
      setEliminando(false);
      setConfirmando(false);
    }
  }

  return (
    <li>
      <img src={foto.url} alt={descripcion} loading="lazy" />
      {!confirmando && (
        <button type="button" className="secundario" onClick={() => setConfirmando(true)}
          aria-label={`Eliminar ${descripcion.toLowerCase()}`}>
          Eliminar
        </button>
      )}
      {confirmando && (
        <span className="acciones">
          <button type="button" onClick={confirmarEliminacion} disabled={eliminando}>
            {eliminando ? 'Eliminando…' : 'Confirmar'}
          </button>
          <button type="button" className="secundario" onClick={() => setConfirmando(false)}>Cancelar</button>
        </span>
      )}
    </li>
  );
}

function FormularioFoto({ productoId, colores, onCargada }) {
  const [color, setColor] = useState('');
  const [archivo, setArchivo] = useState(null);
  const [enviando, setEnviando] = useState(false);
  const [errores, setErrores] = useState({});
  const [error, setError] = useState(null);
  const campoArchivo = useRef(null);

  async function enviar(evento) {
    evento.preventDefault();
    setErrores({});
    setError(null);
    const problema = problemaDelArchivo(archivo);
    if (problema) {
      setErrores({ archivo: problema });
      return;
    }
    setEnviando(true);
    try {
      await cargarFoto(productoId, color, archivo);
      // Se conserva el color: lo habitual es cargar varias fotos del mismo color seguidas.
      setArchivo(null);
      campoArchivo.current.value = '';
      await onCargada();
    } catch (e) {
      setErrores(e.campos ?? {});
      setError(e.message);
    } finally {
      setEnviando(false);
    }
  }

  return (
    <>
      <h3>Cargar foto</h3>
      <form onSubmit={enviar} className="formulario-en-linea">
        <div>
          <label htmlFor="foto-color">Color de la foto</label>
          <input id="foto-color" list="colores-fotos" required maxLength={30} value={color}
            onChange={(e) => setColor(e.target.value)} />
          <datalist id="colores-fotos">
            {colores.map((c) => <option key={c} value={c} />)}
          </datalist>
          {errores.color && <span className="error-campo">{errores.color}</span>}
        </div>
        <div>
          <label htmlFor="foto-archivo">Archivo (JPEG, PNG o WebP, hasta 5 MB)</label>
          <input id="foto-archivo" ref={campoArchivo} type="file" accept={TIPOS_ADMITIDOS.join(',')}
            onChange={(e) => setArchivo(e.target.files[0] ?? null)} />
          {errores.archivo && <span className="error-campo">{errores.archivo}</span>}
        </div>
        <button type="submit" disabled={enviando}>{enviando ? 'Cargando…' : 'Cargar foto'}</button>
        {error && <p role="alert">{error}</p>}
      </form>
    </>
  );
}

// El backend vuelve a comprobar el tipo mirando el contenido del archivo; esto solo evita enviar en vano.
// La falta de archivo también se controla acá (y no con "required") para mostrar el mensaje junto al campo.
function problemaDelArchivo(archivo) {
  if (!archivo) return 'Elegí un archivo.';
  if (!TIPOS_ADMITIDOS.includes(archivo.type)) return 'La foto debe ser una imagen JPEG, PNG o WebP.';
  if (archivo.size > TAMANO_MAXIMO) return 'El archivo pesa más de 5 MB.';
  return null;
}

// El servidor envía las fotos ordenadas por color; se agrupan sin distinguir mayúsculas, igual que él.
function agruparPorColor(fotos) {
  const grupos = [];
  for (const foto of fotos) {
    const ultimo = grupos[grupos.length - 1];
    if (ultimo && ultimo.color.toLowerCase() === foto.color.toLowerCase()) {
      ultimo.fotos.push(foto);
    } else {
      grupos.push({ color: foto.color, fotos: [foto] });
    }
  }
  return grupos;
}

// Colores de las variantes y de las fotos, sin repetir, para sugerirlos al cargar.
function coloresDeLaPrenda(producto) {
  const colores = new Map();
  for (const { color } of [...producto.variantes, ...producto.fotos]) {
    if (!colores.has(color.toLowerCase())) colores.set(color.toLowerCase(), color);
  }
  return [...colores.values()];
}

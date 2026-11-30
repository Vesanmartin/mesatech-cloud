import { useState, useEffect } from 'react';
import { useMsal } from '@azure/msal-react';
import { Table, Spinner, Alert, Card, Form, Button, Row, Col, Badge, ButtonGroup } from 'react-bootstrap';
import { llamarBFF } from '../api/bffClient';
import { useRoles } from '../hooks/useRoles';

const ESTADOS = ['CREADA', 'ASIGNADA', 'EN_PROCESO', 'RESUELTA', 'CERRADA', 'CANCELADA'];
const CANALES = [
  { valor: 'WEB', etiqueta: 'WEB (Portal Web)' },
  { valor: 'CALL_CENTER', etiqueta: 'CALL_CENTER (Teléfono)' },
  { valor: 'WHATSAPP', etiqueta: 'WHATSAPP (Soporte WhatsApp)' },
  { valor: 'CORREO', etiqueta: 'CORREO (Email)' },
  { valor: 'PRESENCIAL', etiqueta: 'PRESENCIAL (Mesa Presencial)' }
];
const SLA_POR_PRIORIDAD = { URGENTE: 2, ALTA: 4, MEDIA: 24, BAJA: 48 };
const FORMULARIO_VACIO = { titulo: '', descripcion: '', categoriaId: '', prioridad: '', canalAtencion: 'WEB' };

function Solicitudes({ usuarioActivo }) {
  const { instance, accounts } = useMsal();
  const [versionApi, setVersionApi] = useState('v1');
  const [mostrarJson, setMostrarJson] = useState(false);
  const [ultimoJsonCreado, setUltimoJsonCreado] = useState(null);

  const [solicitudes, setSolicitudes] = useState([]);
  const [categorias, setCategorias] = useState([]);
  const [prioridades, setPrioridades] = useState([]);
  const [cargando, setCargando] = useState(true);
  const [error, setError] = useState(null);
  const [aviso, setAviso] = useState(null);
  const [formulario, setFormulario] = useState(FORMULARIO_VACIO);

  // Panel RabbitMQ (solo Administrador)
  const [nombreCatTest, setNombreCatTest] = useState('');
  const [descCatTest, setDescCatTest] = useState('');
  const [probandoFlujo, setProbandoFlujo] = useState(false);
  const [logFlujo, setLogFlujo] = useState(null);

  const rolesHook = useRoles();
  const roles = usuarioActivo?.roles?.length ? usuarioActivo.roles : rolesHook;
  const esOperador = roles.includes('ROLE_OPERADOR');
  const esAdmin = roles.includes('ROLE_ADMINISTRADOR');
  const puedeGestionar = esOperador || esAdmin;

  const llamar = (path, options) => llamarBFF(instance, accounts[0], path, options);

  const rutaListado = (ver = versionApi) =>
    puedeGestionar ? `/${ver}/solicitudes` : `/${ver}/solicitudes/mias`;

  const cargarSolicitudes = async (ver = versionApi) => {
    try {
      setSolicitudes((await llamar(rutaListado(ver))) || []);
    } catch (err) {
      setError(`No se pudieron cargar las solicitudes (${ver}): ${err.message}`);
    }
  };

  const cargarCategorias = async () => {
    try {
      setCategorias((await llamar('/v1/categorias-disponibles')) || []);
    } catch (err) {
      setError(`No se pudieron cargar las categorías disponibles: ${err.message}`);
    }
  };

  const cargarPrioridades = async () => {
    try {
      setPrioridades((await llamar('/v1/prioridades')) || []);
    } catch (err) {
      setError(`No se pudieron cargar las prioridades: ${err.message}`);
    }
  };

  useEffect(() => {
    if (accounts.length === 0) return;
    const cargarTodo = async () => {
      setCargando(true);
      await Promise.all([cargarSolicitudes(versionApi), cargarCategorias(), cargarPrioridades()]);
      setCargando(false);
    };
    cargarTodo();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [accounts, puedeGestionar, versionApi]);

  const manejarCambio = (e) => {
    setFormulario({ ...formulario, [e.target.name]: e.target.value });
  };

  const crear = async (e) => {
    e.preventDefault();
    setError(null);
    setAviso(null);
    try {
      const payload = {
        titulo: formulario.titulo,
        descripcion: formulario.descripcion,
        categoriaId: Number(formulario.categoriaId),
        prioridad: formulario.prioridad
      };
      if (versionApi === 'v2') {
        payload.canalAtencion = formulario.canalAtencion || 'WEB';
      }

      const creada = await llamar(`/${versionApi}/solicitudes`, {
        method: 'POST',
        body: JSON.stringify(payload)
      });

      setUltimoJsonCreado({ endpoint: `POST /${versionApi}/solicitudes`, respuesta: creada });
      setAviso(
        versionApi === 'v2'
          ? `Solicitud #${creada.id} creada vía API v2 (categoría "${creada.categoria}", canal ${creada.canalAtencion}, SLA ${creada.slaEstimadoHoras}h).`
          : `Solicitud #${creada.id} creada vía API v1 (categoría "${creada.categoria}", contrato clásico).`
      );
      setFormulario(FORMULARIO_VACIO);
      cargarSolicitudes(versionApi);
    } catch (err) {
      setError(err.message);
    }
  };

  const cambiarEstado = async (id, nuevoEstado) => {
    setError(null);
    setAviso(null);
    try {
      await llamar(`/v1/solicitudes/${id}/estado?nuevoEstado=${nuevoEstado}`, { method: 'PATCH' });
      setAviso(`Solicitud #${id} cambió a ${nuevoEstado}.`);
    } catch (err) {
      setError(err.message);
    }
    cargarSolicitudes(versionApi);
  };

  const publicarCategoria = async (e) => {
    e.preventDefault();
    if (!nombreCatTest.trim()) return;
    setProbandoFlujo(true);
    setLogFlujo({ tipo: 'info', mensaje: `Enviando "${nombreCatTest}" a ms-catalogo...` });
    try {
      const creada = await llamar('/v1/categorias', {
        method: 'POST',
        body: JSON.stringify({ nombre: nombreCatTest, descripcion: descCatTest })
      });
      setLogFlujo({
        tipo: 'success',
        mensaje: `Categoría "${creada.nombre}" (categoriaId=${creada.id}) guardada en RDS Catálogo y evento confirmado por RabbitMQ. ` +
                 `Presiona "↻ Verificar réplica local" para ver cuándo ms-solicitudes la guardó en su RDS.`
      });
      setNombreCatTest('');
      setDescCatTest('');
    } catch (err) {
      setLogFlujo({ tipo: 'danger', mensaje: err.message });
    } finally {
      setProbandoFlujo(false);
    }
  };

  const colorEstado = (estado) => ({
    RESUELTA: 'success', CERRADA: 'dark', EN_PROCESO: 'primary',
    ASIGNADA: 'info', CANCELADA: 'danger'
  }[estado] || 'secondary');

  const slaPreview = SLA_POR_PRIORIDAD[(formulario.prioridad || '').trim().toUpperCase()] || 24;

  if (cargando) return <Spinner animation="border" />;

  return (
    <div>
      {error && <Alert variant="danger" onClose={() => setError(null)} dismissible>{error}</Alert>}
      {aviso && <Alert variant="success" onClose={() => setAviso(null)} dismissible>{aviso}</Alert>}

      {/* Selector de Version de API (Coexistencia real v1 y v2) */}
      <Card className="mb-3 shadow-sm border-primary">
        <Card.Body className="py-2 d-flex justify-content-between align-items-center flex-wrap gap-2">
          <div>
            <strong>Versión de API activa: </strong>
            <Badge bg={versionApi === 'v2' ? 'success' : 'secondary'} className="me-2">
              {versionApi.toUpperCase()}
            </Badge>
            <small className="text-muted">
              {versionApi === 'v1'
                ? 'Contrato clásico congelado (usuarioId plano, canal por defecto WEB)'
                : 'Contrato evolucionado (solicitante.email, canalAtencion elegible y slaEstimadoHoras)'}
            </small>
          </div>
          <div className="d-flex align-items-center gap-2">
            <ButtonGroup size="sm">
              <Button
                variant={versionApi === 'v1' ? 'primary' : 'outline-primary'}
                onClick={() => setVersionApi('v1')}
              >
                API v1 (Legacy)
              </Button>
              <Button
                variant={versionApi === 'v2' ? 'success' : 'outline-success'}
                onClick={() => setVersionApi('v2')}
              >
                API v2 (Extendida)
              </Button>
            </ButtonGroup>
            <Button
              size="sm"
              variant="outline-dark"
              onClick={() => setMostrarJson((prev) => !prev)}
            >
              {mostrarJson ? 'Ocultar JSON' : 'Ver JSON real'}
            </Button>
          </div>
        </Card.Body>
      </Card>

      {/* Formulario de Nueva Solicitud (crea por POST /v1/solicitudes o POST /v2/solicitudes) */}
      <Card className="mb-4 shadow-sm">
        <Card.Body>
          <div className="d-flex justify-content-between align-items-center mb-2">
            <Card.Title className="mb-0">Nueva solicitud</Card.Title>
            <code className="small">POST /{versionApi}/solicitudes</code>
          </div>
          <Form onSubmit={crear}>
            <Row className="g-3">
              <Col md={6}>
                <Form.Label>Título</Form.Label>
                <Form.Control
                  name="titulo"
                  value={formulario.titulo}
                  onChange={manejarCambio}
                  placeholder="Ej: Problemas de conexión a VPN"
                  required
                />
              </Col>
              <Col md={6}>
                <Form.Label>Descripción</Form.Label>
                <Form.Control
                  name="descripcion"
                  value={formulario.descripcion}
                  onChange={manejarCambio}
                  placeholder="Detalle de la solicitud"
                  required
                />
              </Col>
              <Col md={versionApi === 'v2' ? 4 : 6}>
                <Form.Label>Categoría</Form.Label>
                <div className="d-flex gap-2">
                  <Form.Select
                    name="categoriaId"
                    value={formulario.categoriaId}
                    onChange={manejarCambio}
                    required
                  >
                    <option value="">Seleccionar categoría</option>
                    {categorias.map((c) => (
                      <option key={c.categoriaId} value={c.categoriaId}>{c.nombre}</option>
                    ))}
                  </Form.Select>
                  <Button variant="outline-secondary" onClick={cargarCategorias} title="Volver a consultar las categorías disponibles">
                    ↻
                  </Button>
                </div>
                <Form.Text muted>
                  {categorias.length === 0
                    ? 'Aún no hay categorías disponibles. Si se acaba de crear una, espera unos segundos y presiona ↻.'
                    : 'Solo aparecen las categorías que ya llegaron a Solicitudes.'}
                </Form.Text>
              </Col>
              <Col md={versionApi === 'v2' ? 4 : 6}>
                <Form.Label>Prioridad</Form.Label>
                <Form.Select
                  name="prioridad"
                  value={formulario.prioridad}
                  onChange={manejarCambio}
                  required
                >
                  <option value="">Seleccionar prioridad</option>
                  {prioridades.map((p) => (
                    <option key={p.id} value={p.nombre}>{p.nombre}</option>
                  ))}
                </Form.Select>
                {versionApi === 'v2' && formulario.prioridad && (
                  <Form.Text muted>SLA estimado automático: <strong>{slaPreview} horas</strong></Form.Text>
                )}
              </Col>

              {versionApi === 'v2' && (
                <Col md={4}>
                  <Form.Label>Canal de atención <Badge bg="success">v2</Badge></Form.Label>
                  <Form.Select
                    name="canalAtencion"
                    value={formulario.canalAtencion}
                    onChange={manejarCambio}
                  >
                    {CANALES.map((c) => (
                      <option key={c.valor} value={c.valor}>{c.etiqueta}</option>
                    ))}
                  </Form.Select>
                </Col>
              )}
            </Row>
            <Button type="submit" variant={versionApi === 'v2' ? 'success' : 'primary'} className="mt-3">
              Crear vía {versionApi.toUpperCase()}
            </Button>
          </Form>
        </Card.Body>
      </Card>

      {/* Visor opcional de JSON real devuelto por API v1 o v2 */}
      {mostrarJson && (
        <Card className="mb-4 shadow-sm bg-dark text-light">
          <Card.Body>
            <div className="d-flex justify-content-between align-items-center mb-2">
              <strong>Respuesta JSON real · <code>GET {rutaListado(versionApi)}</code></strong>
              <Badge bg={versionApi === 'v2' ? 'success' : 'secondary'}>{solicitudes.length} registro(s)</Badge>
            </div>
            <pre className="mb-2 small" style={{ maxHeight: '220px', overflow: 'auto', color: '#9ef0c8' }}>
              {JSON.stringify(solicitudes.slice(0, 3), null, 2)}
            </pre>
            {ultimoJsonCreado && (
              <>
                <hr className="border-secondary" />
                <strong className="small">Última creación · <code>{ultimoJsonCreado.endpoint}</code></strong>
                <pre className="mb-0 mt-1 small" style={{ maxHeight: '160px', overflow: 'auto', color: '#fde68a' }}>
                  {JSON.stringify(ultimoJsonCreado.respuesta, null, 2)}
                </pre>
              </>
            )}
          </Card.Body>
        </Card>
      )}

      {/* Listado según rol y versión activa */}
      <div className="d-flex justify-content-between align-items-center mb-2 flex-wrap gap-2">
        <div>
          <h5 className="mb-0 d-inline me-2">Listado de solicitudes</h5>
          {puedeGestionar
            ? <Badge bg="primary" className="me-1">Todas ({rutaListado(versionApi)})</Badge>
            : <Badge bg="secondary" className="me-1">Mis solicitudes ({rutaListado(versionApi)})</Badge>}
        </div>
        <Button variant="outline-secondary" size="sm" onClick={() => cargarSolicitudes(versionApi)}>↻ Actualizar</Button>
      </div>

      <Table striped bordered hover responsive className="bg-white shadow-sm">
        <thead className="table-light">
          <tr>
            <th style={{ width: '60px' }}>ID</th>
            <th>Título y detalle</th>
            {puedeGestionar && (
              <th style={{ width: '210px' }}>
                {versionApi === 'v2' ? 'Solicitante (objeto v2)' : 'usuarioId (plano v1)'}
              </th>
            )}
            <th style={{ width: '140px' }}>Categoría</th>
            <th style={{ width: '105px' }}>Prioridad</th>
            {versionApi === 'v2' && <th style={{ width: '125px' }}>Canal (v2)</th>}
            {versionApi === 'v2' && <th style={{ width: '90px' }}>SLA (v2)</th>}
            <th style={{ width: '155px' }}>Estado</th>
            <th style={{ width: '150px' }}>Creada</th>
          </tr>
        </thead>
        <tbody>
          {solicitudes.length === 0 ? (
            <tr>
              <td colSpan={(puedeGestionar ? 7 : 6) + (versionApi === 'v2' ? 2 : 0)} className="text-center text-muted py-4">
                No hay solicitudes registradas.
              </td>
            </tr>
          ) : (
            solicitudes.map((s) => (
              <tr key={s.id}>
                <td><strong>#{s.id}</strong></td>
                <td>
                  <div><strong>{s.titulo}</strong></div>
                  <small className="text-muted">{s.descripcion}</small>
                </td>
                {puedeGestionar && (
                  <td>
                    <small>{versionApi === 'v2' ? s.solicitante?.email : s.usuarioId}</small>
                  </td>
                )}
                <td><span className="badge bg-light text-dark border">{s.categoria}</span></td>
                <td>{s.prioridad}</td>
                {versionApi === 'v2' && (
                  <td><Badge bg="info" text="dark">{s.canalAtencion}</Badge></td>
                )}
                {versionApi === 'v2' && (
                  <td><strong>{s.slaEstimadoHoras}h</strong></td>
                )}
                <td>
                  {puedeGestionar ? (
                    <Form.Select
                      size="sm"
                      value={s.estado}
                      onChange={(e) => cambiarEstado(s.id, e.target.value)}
                    >
                      {ESTADOS.map((estado) => (
                        <option key={estado} value={estado}>{estado}</option>
                      ))}
                    </Form.Select>
                  ) : (
                    <Badge bg={colorEstado(s.estado)}>{s.estado}</Badge>
                  )}
                </td>
                <td><small>{s.fechaCreacion ? new Date(s.fechaCreacion).toLocaleString('es-CL') : ''}</small></td>
              </tr>
            ))
          )}
        </tbody>
      </Table>

      {/* Panel RabbitMQ (solo Administrador) */}
      {esAdmin && (
        <Card className="mt-4 shadow-sm border-0">
          <Card.Body>
            <div className="d-flex justify-content-between align-items-center mb-3">
              <h5 className="mb-0">
                <span className="me-2">🐇</span>
                Flujo de Sincronización Asíncrona (RabbitMQ)
              </h5>
              <Button variant="outline-secondary" size="sm" onClick={cargarCategorias}>
                ↻ Verificar réplica local
              </Button>
            </div>

            <Row className="g-3 text-center mb-3">
              <Col md={4}>
                <div className="p-3 border rounded bg-light h-100 text-start">
                  <div className="d-flex justify-content-between align-items-center mb-2">
                    <strong>1. Publicador</strong>
                    <Badge bg="primary">ms-catalogo · EC2 Catálogo</Badge>
                  </div>
                  <small className="text-muted d-block">
                    Guarda en RDS Catálogo y publica el evento CATEGORIA_CREADA:
                  </small>
                  <div className="mt-2 small">
                    <div><strong>Exchange:</strong> <code>catalogo.exchange</code> (direct)</div>
                    <div><strong>Routing Key:</strong> <code>categoria.creada</code></div>
                  </div>
                </div>
              </Col>

              <Col md={4}>
                <div className="p-3 border rounded bg-light h-100 text-start">
                  <div className="d-flex justify-content-between align-items-center mb-2">
                    <strong>2. Message Broker</strong>
                    <Badge bg="warning" text="dark">RabbitMQ 4.1 · EC2 RabbitMQ</Badge>
                  </div>
                  <small className="text-muted d-block">
                    Enruta y retiene los mensajes en una cola durable:
                  </small>
                  <div className="mt-2 small">
                    <div><strong>Virtual host:</strong> <code>mesatech</code> · <strong>AMQP:</strong> <code>5672</code></div>
                    <div><strong>Cola durable:</strong> <code>solicitudes.catalogo.queue</code></div>
                  </div>
                </div>
              </Col>

              <Col md={4}>
                <div className="p-3 border rounded bg-light h-100 text-start">
                  <div className="d-flex justify-content-between align-items-center mb-2">
                    <strong>3. Consumidor</strong>
                    <Badge bg="success">ms-solicitudes · EC2 Solicitudes</Badge>
                  </div>
                  <small className="text-muted d-block">
                    Consume el mensaje, guarda la copia en su RDS y recién ahí confirma (ACK):
                  </small>
                  <div className="mt-2 small">
                    <div><strong>Listener:</strong> <code>@RabbitListener</code> (modo AUTO)</div>
                    <div><strong>Tabla local:</strong> <code>categorias_locales</code></div>
                  </div>
                </div>
              </Col>
            </Row>

            <div className="p-3 border rounded bg-white mb-3">
              <small className="text-muted d-block mb-2">
                <strong>Publicar una nueva categoría y seguir su recorrido:</strong>
              </small>
              <Form onSubmit={publicarCategoria}>
                <Row className="g-2 align-items-center">
                  <Col md={4}>
                    <Form.Control
                      size="sm"
                      placeholder="Nombre de nueva categoría (ej: Impresoras)"
                      value={nombreCatTest}
                      onChange={(e) => setNombreCatTest(e.target.value)}
                      required
                    />
                  </Col>
                  <Col md={5}>
                    <Form.Control
                      size="sm"
                      placeholder="Descripción (opcional)"
                      value={descCatTest}
                      onChange={(e) => setDescCatTest(e.target.value)}
                    />
                  </Col>
                  <Col md={3}>
                    <Button type="submit" variant="primary" size="sm" className="w-100" disabled={probandoFlujo}>
                      {probandoFlujo ? 'Publicando...' : 'Publicar en RabbitMQ'}
                    </Button>
                  </Col>
                </Row>
              </Form>

              {logFlujo && (
                <Alert variant={logFlujo.tipo} className="mt-3 mb-0 py-2 small" dismissible onClose={() => setLogFlujo(null)}>
                  {logFlujo.mensaje}
                </Alert>
              )}

              <small className="text-muted d-block mt-2">
                Estado de la cola (Ready, Unacked, Consumers): panel de administración de RabbitMQ, puerto <code>15672</code> de EC2 RabbitMQ.
              </small>
            </div>

            <div className="bg-light p-2 rounded border small d-flex justify-content-between align-items-center flex-wrap gap-2">
              <div>
                <strong>Categorías sincronizadas en réplica local ({categorias.length}): </strong>
                {categorias.map((c) => (
                  <Badge key={c.categoriaId} bg="secondary" className="me-1">
                    {c.nombre}
                  </Badge>
                ))}
              </div>
              <span className="text-muted small">Endpoint: <code>/v1/categorias-disponibles</code></span>
            </div>
          </Card.Body>
        </Card>
      )}
    </div>
  );
}

export default Solicitudes;
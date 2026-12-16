import { useEffect, useMemo, useRef, useState } from 'react';
import { BufferTarget, CanvasSource, Mp4OutputFormat, Output, Quality } from 'mediabunny';

type Photo = { id: string; url: string; file: File; image: ImageBitmap; seconds: number };
const WIDTH = 1080;
const HEIGHT = 1920;
const FPS = 30;
const clamp = (v: number, min: number, max: number) => Math.max(min, Math.min(max, v));
const smoothStep = (value: number) => { const t = clamp(value, 0, 1); return t * t * (3 - 2 * t); };

function drawFrame(ctx: CanvasRenderingContext2D, photos: Photo[], seconds: number, firstMovesRight: boolean) {
  ctx.fillStyle = '#000';
  ctx.fillRect(0, 0, WIDTH, HEIGHT);
  if (!photos.length) return 0;
  const total = photos.reduce((sum, photo) => sum + photo.seconds, 0);
  let time = clamp(seconds, 0, Math.max(0, total - 1 / FPS));
  let index = 0;
  let clipStart = 0;
  while (index < photos.length - 1 && time >= clipStart + photos[index].seconds) {
    clipStart += photos[index].seconds;
    index++;
  }
  const photo = photos[index];
  const local = clamp((time - clipStart) / photo.seconds, 0, 1);
  const eased = smoothStep(local);
  const scale = Math.max(WIDTH / photo.image.width, HEIGHT / photo.image.height) * 1.5;
  const drawWidth = photo.image.width * scale;
  const drawHeight = photo.image.height * scale;
  const overflowX = Math.max(0, drawWidth - WIDTH);
  const movesRight = index % 2 === 0 ? firstMovesRight : !firstMovesRight;
  const x = movesRight ? -overflowX * eased : -overflowX * (1 - eased);
  const y = (HEIGHT - drawHeight) / 2;
  ctx.drawImage(photo.image, x, y, drawWidth, drawHeight);
  return index;
}

async function decodePhoto(file: File): Promise<ImageBitmap> {
  const original = await createImageBitmap(file);
  const scale = Math.min(1, 2560 / Math.max(original.width, original.height));
  if (scale === 1) return original;
  const resized = await createImageBitmap(original, {
    resizeWidth: Math.max(1, Math.round(original.width * scale)),
    resizeHeight: Math.max(1, Math.round(original.height * scale)),
    resizeQuality: 'high'
  });
  original.close();
  return resized;
}

export default function App() {
  const [photos, setPhotos] = useState<Photo[]>([]);
  const [active, setActive] = useState(0);
  const [playing, setPlaying] = useState(false);
  const [elapsed, setElapsed] = useState(0);
  const [firstMovesRight, setFirstMovesRight] = useState(() => Math.random() < 0.5);
  const [exporting, setExporting] = useState(false);
  const [exportProgress, setExportProgress] = useState(0);
  const [message, setMessage] = useState('Adicione fotografias para começar.');
  const canvasRef = useRef<HTMLCanvasElement>(null);
  const startRef = useRef(0);
  const photosRef = useRef<Photo[]>([]);
  const total = useMemo(() => photos.reduce((sum, photo) => sum + photo.seconds, 0), [photos]);
  photosRef.current = photos;

  useEffect(() => () => {
    photosRef.current.forEach(photo => { photo.image.close(); URL.revokeObjectURL(photo.url); });
  }, []);

  useEffect(() => {
    if (!playing || !photos.length) return;
    const started = startRef.current;
    let raf = 0;
    const tick = (now: number) => {
      const time = (now - started) / 1000;
      if (time >= total) {
        setElapsed(total);
        setPlaying(false);
        setMessage('Prévia concluída.');
        return;
      }
      setElapsed(time);
      raf = requestAnimationFrame(tick);
    };
    raf = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(raf);
  }, [playing, photos, total]);

  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext('2d', { alpha: false });
    if (!ctx) return;
    const index = drawFrame(ctx, photos, elapsed, firstMovesRight);
    setActive(current => current === index ? current : index);
  }, [photos, elapsed, firstMovesRight]);

  async function addFiles(files: FileList | null) {
    if (!files || exporting) return;
    const incoming = Array.from(files).filter(file => file.type.startsWith('image/'));
    if (!incoming.length) return;
    setMessage('Carregando e preparando fotografias…');
    const added: Photo[] = [];
    for (const file of incoming) {
      let url = '';
      try {
        url = URL.createObjectURL(file);
        const image = await decodePhoto(file);
        added.push({ id: crypto.randomUUID(), url, file, image, seconds: 3 });
      } catch {
        if (url) URL.revokeObjectURL(url);
      }
    }
    if (added.length) {
      setPhotos(old => {
        if (!old.length) setFirstMovesRight(Math.random() < 0.5);
        return [...old, ...added];
      });
      setElapsed(0);
      setActive(0);
      setMessage(`${added.length} fotografia(s) adicionada(s).`);
    } else {
      setMessage('Não foi possível decodificar as imagens selecionadas.');
    }
  }

  function updateDuration(index: number, seconds: number) {
    setPlaying(false);
    setPhotos(old => old.map((photo, i) => i === index ? { ...photo, seconds: clamp(seconds, 1, 30) } : photo));
  }

  function movePhoto(index: number, delta: number) {
    setPlaying(false);
    setPhotos(old => {
      const next = [...old];
      const target = index + delta;
      if (target < 0 || target >= next.length) return old;
      [next[index], next[target]] = [next[target], next[index]];
      return next;
    });
  }

  function removePhoto(index: number) {
    setPlaying(false);
    const photo = photos[index];
    photo.image.close();
    URL.revokeObjectURL(photo.url);
    setPhotos(old => old.filter((_, i) => i !== index));
    setElapsed(0);
    setActive(0);
  }

  function selectPhoto(index: number) {
    setPlaying(false);
    setActive(index);
    setElapsed(photos.slice(0, index).reduce((sum, photo) => sum + photo.seconds, 0));
  }

  async function exportMp4() {
    if (!photos.length || exporting) return;
    if (!('createImageBitmap' in window) || !('OffscreenCanvas' in window || 'HTMLCanvasElement' in window)) {
      setMessage('Este navegador não oferece os recursos necessários para renderização.');
      return;
    }
    const canvas = document.createElement('canvas');
    canvas.width = WIDTH;
    canvas.height = HEIGHT;
    const ctx = canvas.getContext('2d', { alpha: false });
    if (!ctx) { setMessage('Não foi possível iniciar o renderizador.'); return; }

    setPlaying(false);
    setExporting(true);
    setExportProgress(0);
    setMessage('Preparando codificador H.264…');
    const target = new BufferTarget();
    const output = new Output({ format: new Mp4OutputFormat(), target });
    const source = new CanvasSource(canvas, {
      codec: 'avc',
      quality: new Quality('high'),
      latencyMode: 'quality',
      hardwareAcceleration: 'no-preference'
    });
    output.addVideoTrack(source, { frameRate: FPS });
    const frameCount = Math.ceil(total * FPS);
    try {
      await output.start();
      for (let frame = 0; frame < frameCount; frame++) {
        const time = frame / FPS;
        drawFrame(ctx, photos, time, firstMovesRight);
        await source.add(time, 1 / FPS);
        if (frame % 15 === 0 || frame === frameCount - 1) {
          setExportProgress(Math.round(((frame + 1) / frameCount) * 100));
          setMessage(`Renderizando MP4… ${Math.round(((frame + 1) / frameCount) * 100)}%`);
          await new Promise<void>(resolve => requestAnimationFrame(() => resolve()));
        }
      }
      source.close();
      await output.finalize();
      const data = target.buffer;
      if (!data) throw new Error('O renderizador não retornou os dados do MP4.');
      const blob = new Blob([data], { type: 'video/mp4' });
      const url = URL.createObjectURL(blob);
      const link = document.createElement('a');
      link.href = url;
      link.download = `MotionFrame-${new Date().toISOString().replace(/[:.]/g, '-')}.mp4`;
      document.body.appendChild(link);
      link.click();
      link.remove();
      setTimeout(() => URL.revokeObjectURL(url), 60_000);
      setExportProgress(100);
      setMessage('MP4 exportado. Verifique a pasta de downloads do navegador.');
    } catch (error) {
      source.close();
      setMessage(`Falha na exportação: ${error instanceof Error ? error.message : String(error)}`);
    } finally {
      setExporting(false);
    }
  }

  return <main className="shell">
    <header><div className="brand">MOTION<span>FRAME</span></div><span className="tag">CINEMATIC PHOTO MOTION</span></header>
    <section className="intro"><p className="eyebrow">PHOTO MOTION STUDIO</p><h1>Suas fotos.<br/><em>Em movimento.</em></h1><p>Monte uma sequência vertical com movimento horizontal automático.</p></section>
    <section className="workspace">
      <div className="preview">
        <div className="preview-head"><span>PRÉVIA 9:16</span><span>{photos.length} IMAGENS</span></div>
        <div className="frame"><canvas ref={canvasRef} width={WIDTH} height={HEIGHT}/>{!photos.length&&<div className="empty">Adicione fotografias<br/>para visualizar o projeto</div>}</div>
        <div className="controls"><button disabled={!photos.length||exporting} onClick={()=>{if(playing){setPlaying(false);setMessage('Prévia pausada.');}else{startRef.current=performance.now()-elapsed*1000;setPlaying(true);setMessage('Reproduzindo prévia…');}}}>{playing?'Pausar':'Reproduzir'}</button><span>{elapsed.toFixed(1)}s / {total.toFixed(1)}s</span></div>
      </div>
      <div className="panel">
        <div className="panel-title"><h2>Sequência</h2><label className="upload">+ Adicionar fotos<input type="file" accept="image/*" multiple disabled={exporting} onChange={e=>{void addFiles(e.target.files);e.currentTarget.value='';}}/></label></div>
        {photos.length===0?<div className="drop">Selecione várias fotografias da galeria ou do computador.</div>:photos.map((photo,index)=><article className={'photo '+(active===index?'selected':'')} key={photo.id} onClick={()=>selectPhoto(index)}>
          <img src={photo.url} alt={`Fotografia ${index+1}`}/>
          <div className="photo-info"><b>Imagem {index+1}</b><small>Duração individual</small><div className="duration"><button disabled={exporting} onClick={e=>{e.stopPropagation();updateDuration(index,photo.seconds-1);}}>−</button><span>{photo.seconds}s</span><button disabled={exporting} onClick={e=>{e.stopPropagation();updateDuration(index,photo.seconds+1);}}>+</button></div></div>
          <div className="order"><button disabled={exporting||index===0} onClick={e=>{e.stopPropagation();movePhoto(index,-1);}}>↑</button><button disabled={exporting||index===photos.length-1} onClick={e=>{e.stopPropagation();movePhoto(index,1);}}>↓</button><button disabled={exporting} onClick={e=>{e.stopPropagation();removePhoto(index);}}>×</button></div>
        </article>)}
        <div className="settings"><h3>Configuração automática</h3><p>Zoom fixo: 1,5× (50%)</p><p>Movimento: horizontal e suave</p><p>Direção inicial: aleatória · alternância automática</p><p>Formato: 1080 × 1920 · 30 FPS · H.264</p></div>
        <button className="export" disabled={!photos.length||exporting} onClick={()=>void exportMp4()}>{exporting?'Exportando…':'Exportar vídeo MP4'}</button>
        {exporting&&<div className="progress"><div style={{width:`${exportProgress}%`}}/></div>}
        <p className="notice" role="status">{message}</p>
      </div>
    </section>
    <footer>MotionFrame · renderização local · MP4 H.264</footer>
  </main>;
}

async function createPagesUnityInstance(canvas, config, progress) {
  const parts = [];
  for (const [path, size] of pagesDataParts[config.dataUrl]) {
    const response = await fetch(path);
    if (!response.ok) throw new Error('Falha ao carregar ' + path);
    const part = await response.blob();
    if (part.size !== size) throw new Error('Dados incompletos em ' + path);
    parts.push(part);
  }
  const dataUrl = URL.createObjectURL(new Blob(parts, {type: 'application/octet-stream'}));
  try {
    return await createUnityInstance(canvas, {...config, dataUrl}, progress);
  } finally {
    URL.revokeObjectURL(dataUrl);
  }
}

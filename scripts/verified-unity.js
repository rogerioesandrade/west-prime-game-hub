// Unity expects a binary archive even when the host returns HTTP 200 with an HTML error page.
async function createVerifiedUnityInstance(canvas, config, progress) {
  const url = new URL(config.dataUrl, document.baseURI);
  let data;
  for (let attempt = 0; attempt < 2; attempt++) {
    try {
      if (attempt) url.searchParams.set('retry', Date.now());
      const response = await fetch(url, {cache: attempt ? 'reload' : 'default'});
      if (!response.ok) throw new Error();
      const file = await response.blob();
      if (await file.slice(0, 16).text() !== 'UnityWebData1.0\0') throw new Error();
      data = file;
      break;
    } catch {
      if (attempt) {
        const retry = document.createElement('button');
        retry.textContent = 'Tentar novamente';
        retry.onclick = () => location.reload();
        document.querySelector('.panel').append(retry);
        throw new Error('Não foi possível carregar os dados do jogo (' + config.dataUrl + ').');
      }
    }
  }
  const dataUrl = URL.createObjectURL(data);
  try {
    return await createUnityInstance(canvas, {...config, dataUrl}, progress);
  } finally {
    URL.revokeObjectURL(dataUrl);
  }
}

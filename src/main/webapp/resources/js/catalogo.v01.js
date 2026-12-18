pdfjsLib.GlobalWorkerOptions.workerSrc = 'https://cdnjs.cloudflare.com/ajax/libs/pdf.js/3.11.174/pdf.worker.min.js';

(async function () {
    const loader = document.getElementById('loader');
    const loaderText = document.getElementById('loader-text');
    const pageInfo = document.getElementById('page-info');
    const inputPage = document.getElementById('input-page');
    const pageTotal = document.getElementById('page-total');
    const zoomInfo = document.getElementById('zoom-info');
    const btnPrev = document.getElementById('btn-prev');
    const btnNext = document.getElementById('btn-next');
    const btnZoomIn = document.getElementById('btn-zoom-in');
    const btnZoomOut = document.getElementById('btn-zoom-out');
    const btnDownload = document.getElementById('btn-download');
    const spreadEl = document.getElementById('spread');
    const leftEl = document.getElementById('page-left');
    const rightEl = document.getElementById('page-right');
    const bookContainer = document.getElementById('book-container');
    const bodyEl = document.body;

    const btnBookmark = document.getElementById('btn-bookmark');
    const iconBookmark = document.getElementById('icon-bookmark');
    const btnBookmarksList = document.getElementById('btn-bookmarks-list');
    const bookmarksMenu = document.getElementById('bookmarks-menu');
    const btnShareWa = document.getElementById('btn-share-wa');

    const isMobile = window.innerWidth <= 768;
    
    // ===================== TOUR GUIADO DE USUARIO =====================
    const tourOverlay = document.getElementById('tour-overlay');
    const tourTooltip = document.getElementById('tour-tooltip');
    const tourTitle = document.getElementById('tour-title');
    const tourDesc = document.getElementById('tour-desc');
    const tourStepInfo = document.getElementById('tour-step-info');
    const tourBtnNext = document.getElementById('tour-btn-next');
    const tourBtnSkip = document.getElementById('tour-btn-skip');
    const tourSpotlight = document.getElementById('tour-spotlight');
    const tourArrow = document.getElementById('tour-arrow');

    const tourSteps = [
        {
            elementId: 'page-container',
            title: 'Navegación de páginas',
            desc: 'Usa las flechas o escribe directamente el número de página al que deseas saltar.'
        },
        {
            elementId: 'btn-bookmark',
            title: 'Guardar Marcador',
            desc: 'Haz clic aquí para guardar esta página en tus marcadores favoritos.'
        },
        {
            elementId: 'btn-bookmarks-list',
            title: 'Páginas Guardadas',
            desc: 'Consulta la lista de páginas que has guardado previamente para un acceso rápido.'
        },
        {
            elementId: 'btn-zoom-out',
            title: 'Control de Zoom',
            desc: 'Disminuye el tamaño del catálogo para ver los productos al detalle.'
        },
        {
            elementId: 'btn-zoom-in',
            title: 'Control de Zoom',
            desc: 'Aumenta el tamaño del catálogo para ver los productos al detalle.'
        },
        {
            elementId: 'btn-download',
            title: 'Descargar',
            desc: 'Descarga el catálogo completo a su dispositivo.'
        },
        ...(isMobile ? [{
            elementId: 'btn-share-wa',
            title: 'Compartir en WhatsApp',
            desc: 'Envía tu lista de páginas favoritas fácilmente por WhatsApp.'
        }] : []) 
    ];

    let currentTourStep = 0;
    let currentHighlightedElement = null;

    function startTour() {
        if (!tourOverlay || !tourTooltip || !tourSpotlight) return;
        if (localStorage.getItem('cat_tour_seen')) return;

        currentTourStep = 0;
        tourOverlay.style.display = 'block';
        tourSpotlight.style.display = 'block';
        tourTooltip.style.display = 'block';
        showStep(currentTourStep);
    }

    function showStep(index) {
        clearElementHighlight();

        if (!tourTooltip || !tourTitle || !tourDesc || !tourStepInfo || !tourBtnNext) return;

        const step = tourSteps[index];
        const el = document.getElementById(step.elementId);

        if (!el) {
            nextStep();
            return;
        }

        currentHighlightedElement = el;
        
        const toolbar = el.closest('.toolbar');
        if (toolbar) {
            toolbar.style.position = 'relative';
            toolbar.style.zIndex = '100002';
        }
        
        el.style.position = 'relative';
        el.style.zIndex = '100002';

        const rect = el.getBoundingClientRect();
        const padding = 6;

        tourSpotlight.style.top = (rect.top - padding) + 'px';
        tourSpotlight.style.left = (rect.left - padding) + 'px';
        tourSpotlight.style.width = (rect.width + (padding * 2)) + 'px';
        tourSpotlight.style.height = (rect.height + (padding * 2)) + 'px';

        let tooltipTop = rect.bottom + 14;
        let tooltipLeft = rect.left + (rect.width / 2) - 130;

        if (tooltipLeft < 10) tooltipLeft = 10;
        if (tooltipLeft + 260 > window.innerWidth) tooltipLeft = window.innerWidth - 270;

        tourTooltip.style.top = tooltipTop + 'px';
        tourTooltip.style.left = tooltipLeft + 'px';

        if (tourArrow) {
            const arrowX = (rect.left + (rect.width / 2)) - tooltipLeft - 6;
            tourArrow.style.top = '-7px';
            tourArrow.style.left = Math.max(12, Math.min(236, arrowX)) + 'px';
        }

        tourTitle.textContent = step.title;
        tourDesc.textContent = step.desc;
        tourStepInfo.textContent = `${index + 1}/${tourSteps.length}`;
        tourBtnNext.textContent = (index === tourSteps.length - 1) ? 'Finalizar' : 'Siguiente';
    }

    function clearElementHighlight() {
        if (currentHighlightedElement) {
            currentHighlightedElement.style.position = '';
            currentHighlightedElement.style.zIndex = '';

            const toolbar = currentHighlightedElement.closest('.toolbar');
            if (toolbar) {
                toolbar.style.position = '';
                toolbar.style.zIndex = '';
            }

            currentHighlightedElement = null;
        }
    }

    function nextStep() {
        clearElementHighlight();
        currentTourStep++;

        if (currentTourStep < tourSteps.length) {
            showStep(currentTourStep);
        } else {
            closeTour();
        }
    }

    function closeTour() {
        clearElementHighlight();
        if (tourOverlay) tourOverlay.style.display = 'none';
        if (tourSpotlight) tourSpotlight.style.display = 'none';
        if (tourTooltip) tourTooltip.style.display = 'none';
        localStorage.setItem('cat_tour_seen', 'true');
    }

    if (tourBtnNext) tourBtnNext.addEventListener('click', nextStep);
    if (tourBtnSkip) tourBtnSkip.addEventListener('click', closeTour);

    setTimeout(startTour, 1000);

    // Context path
    let contextPath = '#{facesContext.externalContext.requestContextPath}';
    if (!contextPath || contextPath.charAt(0) === '#') {
        const parts = window.location.pathname.split('/');
        contextPath = (parts.length > 1 && parts[1]) ? '/' + parts[1] : '';
    }

    const urlParams = new URLSearchParams(window.location.search);
    const encryptedId = urlParams.get('c');
    if (!encryptedId) {
        loaderText.textContent = 'Error: Identificador no válido.';
        return;
    }

    const storageKey = 'cat_bookmarks_' + encryptedId;
    const pdfUrl = contextPath + '/dynamic/catalogo.pdf?c=' + encodeURIComponent(encryptedId);

    let pdf = null;
    let totalPages = 0;
    let currentPage = 1;
    let isAnimating = false;
    let zoom = 1.0;
    const ZOOM_STEP = 0.15;
    const ZOOM_MIN = 0.6;
    const ZOOM_MAX = 3.0;

    try {
        loaderText.textContent = 'Cargando catálogo…';
        const loadingTask = pdfjsLib.getDocument({
            url: pdfUrl,
            disableAutoFetch: true,
            disableStream: false
        });

        loadingTask.onProgress = function (progressData) {
            if (progressData.total > 0) {
                const porcentaje = Math.round((progressData.loaded / progressData.total) * 100);
                const mbRecibidos = (progressData.loaded / (1024 * 1024)).toFixed(1);
                const mbTotales = (progressData.total / (1024 * 1024)).toFixed(1);
                loaderText.textContent = 'Cargando catálogo… ' + porcentaje + '% (' + mbRecibidos + ' MB de ' + mbTotales + ' MB)';
            }
        };

        pdf = await loadingTask.promise;
        totalPages = pdf.numPages;

        loader.classList.add('hidden');
        setTimeout(() => loader.style.display = 'none', 450);

        updateButtons();
        updateZoomInfo();
        await renderCurrent();

    } catch (err) {
        console.error('Error al cargar el PDF:', err);

        const spinner = loader.querySelector('.spinner');
        if (spinner) {
            spinner.style.display = 'none';
        }

        if (err.name === 'MissingPDFException' || (err.message && err.message.includes('Missing PDF'))) {
            loaderText.textContent = 'El catálogo solicitado no existe o no se encuentra disponible.';
        } else if (err.name === 'InvalidPDFException') {
            loaderText.textContent = 'El archivo del catálogo está dañado o no tiene un formato válido.';
        } else {
            loaderText.textContent = 'Ocurrió un error al cargar el catálogo. Intenta nuevamente más tarde.';
        }
    }

    function shareBookmarksViaWhatsApp() {
        const bookmarks = getBookmarks();

        if (bookmarks.length === 0) {
            alert('Aún no tienes páginas guardadas en tus marcadores.');
            return;
        }

        const paginasTexto = bookmarks.join(', ');
        const currentUrl = window.location.href;

        const mensaje = `¡Hola! Te comparto mis páginas favoritas del catálogo:\n\n` +
                `📌 *Páginas:* ${paginasTexto}\n\n` +
                `🔗 *Ver catálogo:* ${currentUrl}`;

        const waUrl = `https://api.whatsapp.com/send?text=${encodeURIComponent(mensaje)}`;
        window.open(waUrl, '_blank');
    }

    if (btnShareWa) {
        btnShareWa.addEventListener('click', shareBookmarksViaWhatsApp);
    }

    btnDownload.addEventListener('click', async () => {
        if (btnDownload.disabled) return;

        btnDownload.disabled = true;
        loaderText.textContent = 'Iniciando descarga completa…';
        const spinner = loader.querySelector('.spinner');
        if (spinner) spinner.style.display = 'block';

        loader.style.display = 'flex';
        loader.classList.remove('hidden');

        try {
            const response = await fetch(pdfUrl);
            if (!response.ok) throw new Error('Error al obtener el archivo');

            const blob = await response.blob();
            const blobUrl = URL.createObjectURL(blob);

            const a = document.createElement('a');
            a.href = blobUrl;
            a.download = 'catalogo.pdf';
            document.body.appendChild(a);
            a.click();
            document.body.removeChild(a);
            URL.revokeObjectURL(blobUrl);
        } catch (e) {
            console.error('Error durante la descarga:', e);
            alert('No se pudo descargar el archivo.');
        } finally {
            setTimeout(() => {
                loader.classList.add('hidden');
                setTimeout(() => {
                    loader.style.display = 'none';
                    btnDownload.disabled = false;
                }, 300);
            }, 500);
        }
    });

    // ===================== COLOR ADAPTATIVO =====================
    function rgbToHsl(r, g, b) {
        r /= 255; g /= 255; b /= 255;
        const max = Math.max(r, g, b), min = Math.min(r, g, b);
        let h, s, l = (max + min) / 2;

        if (max === min) {
            h = s = 0;
        } else {
            const d = max - min;
            s = l > 0.5 ? d / (2 - max - min) : d / (max + min);
            switch (max) {
                case r: h = (g - b) / d + (g < b ? 6 : 0); break;
                case g: h = (b - r) / d + 2; break;
                case b: h = (r - g) / d + 4; break;
            }
            h /= 6;
        }
        return {h: Math.round(h * 360), s: Math.round(s * 100), l: Math.round(l * 100)};
    }

    function extractDominantColor(canvas) {
        const ctx = canvas.getContext('2d', {willReadFrequently: true});
        const w = canvas.width;
        const h = canvas.height;
        let imgData;

        try {
            imgData = ctx.getImageData(0, 0, w, h).data;
        } catch (e) {
            return {r: 60, g: 20, b: 90};
        }

        const colorCounts = {};
        let maxScore = -1;
        let vibrantRGB = {r: 50, g: 50, b: 80};
        const step = 12 * 4;

        for (let i = 0; i < imgData.length; i += step) {
            const r = imgData[i];
            const g = imgData[i + 1];
            const b = imgData[i + 2];
            const a = imgData[i + 3];

            if (a < 128) continue;

            const hsl = rgbToHsl(r, g, b);
            if (hsl.l > 82 || hsl.l < 15 || hsl.s < 25) continue;

            const qR = Math.floor(r / 20) * 20;
            const qG = Math.floor(g / 20) * 20;
            const qB = Math.floor(b / 20) * 20;
            const key = `${qR},${qG},${qB}`;

            colorCounts[key] = (colorCounts[key] || 0) + 1;
            const score = colorCounts[key] * (hsl.s / 10);

            if (score > maxScore) {
                maxScore = score;
                vibrantRGB = {r: qR, g: qG, b: qB};
            }
        }

        return vibrantRGB;
    }

    function applyAdaptiveBackground(canvas) {
        if (!canvas) return;
        const rgb = extractDominantColor(canvas);
        const hsl = rgbToHsl(rgb.r, rgb.g, rgb.b);

        const colorA = `rgb(${rgb.r}, ${rgb.g}, ${rgb.b})`;
        const hueB = (hsl.h + 30) % 360;
        const colorB = `hsl(${hueB}, ${hsl.s}%, ${Math.max(20, hsl.l - 15)}%)`;
        const colorDark = `rgb(${Math.floor(rgb.r * 0.15)}, ${Math.floor(rgb.g * 0.15)}, ${Math.floor(rgb.b * 0.2)})`;

        bodyEl.style.background = `radial-gradient(circle at 20% 30%, ${colorA} 0%, ${colorDark} 70%), 
                               radial-gradient(circle at 80% 70%, ${colorB} 0%, ${colorDark} 70%)`;
    }

    // ===================== RENDERIZADO ADAPTATIVO =====================
    async function renderCurrent() {
        leftEl.innerHTML = '';
        rightEl.innerHTML = '';
        leftEl.classList.remove('empty');
        rightEl.classList.remove('empty');

        let mainCanvas = null;

        if (isMobile) {
            rightEl.style.display = 'block';
            btnShareWa.style.display = '';
            const targetWidth = (window.innerWidth - 20) * zoom;
            mainCanvas = await renderPageByWidth(currentPage, leftEl, targetWidth);

            pageInfo.textContent = currentPage;
            inputPage.value = currentPage;
            pageTotal.textContent = '/ ' + totalPages;
        } else {
            btnShareWa.style.display = 'none';
            rightEl.style.display = 'block';
            const baseMaxHeight = Math.min(window.innerHeight - 120, 760);
            const maxH = baseMaxHeight * zoom;

            const leftNum = currentPage % 2 === 0 ? currentPage - 1 : currentPage;
            const rightNum = leftNum + 1;

            if (leftNum >= 1 && leftNum <= totalPages) {
                mainCanvas = await renderPageByHeight(leftNum, leftEl, maxH);
            } else {
                leftEl.classList.add('empty');
            }

            if (rightNum <= totalPages) {
                await renderPageByHeight(rightNum, rightEl, maxH);
            } else {
                rightEl.classList.add('empty');
            }

            const from = leftNum;
            const to = Math.min(rightNum, totalPages);
            pageInfo.textContent = (from === to) ? from : from + '-' + to;
            inputPage.value = leftNum;
            pageTotal.textContent = '/ ' + totalPages;
        }

        spreadEl.style.setProperty('--zoom', zoom);
        if (mainCanvas) applyAdaptiveBackground(mainCanvas);
        updateBookmarkState();
    }

    async function renderPageByWidth(pageNum, container, targetWidth) {
        const page = await pdf.getPage(pageNum);
        const viewport = page.getViewport({scale: 1});
        const scale = targetWidth / viewport.width;
        const scaled = page.getViewport({scale: scale});

        const canvas = document.createElement('canvas');
        canvas.width = scaled.width;
        canvas.height = scaled.height;

        container.style.width = scaled.width + 'px';
        container.style.height = scaled.height + 'px';
        container.appendChild(canvas);

        await page.render({
            canvasContext: canvas.getContext('2d'),
            viewport: scaled
        }).promise;

        return canvas;
    }

    async function renderPageByHeight(pageNum, container, maxH) {
        const page = await pdf.getPage(pageNum);
        const viewport = page.getViewport({scale: 1});
        const scale = maxH / viewport.height;
        const scaled = page.getViewport({scale: scale});

        const canvas = document.createElement('canvas');
        canvas.width = scaled.width;
        canvas.height = scaled.height;

        container.style.width = scaled.width + 'px';
        container.style.height = scaled.height + 'px';
        container.appendChild(canvas);

        await page.render({
            canvasContext: canvas.getContext('2d'),
            viewport: scaled
        }).promise;

        return canvas;
    }

    // ===================== CONTROLES Y ZOOM =====================
    function updateZoomInfo() {
        zoomInfo.textContent = Math.round(zoom * 100) + '%';
        btnZoomIn.disabled = zoom >= ZOOM_MAX;
        btnZoomOut.disabled = zoom <= ZOOM_MIN;
    }

    let zoomTimeout;
    async function changeZoom(newZoom) {
        const clampedZoom = Math.max(ZOOM_MIN, Math.min(ZOOM_MAX, newZoom));
        if (clampedZoom === zoom) return;
        zoom = clampedZoom;
        updateZoomInfo();

        clearTimeout(zoomTimeout);
        zoomTimeout = setTimeout(async () => {
            await renderCurrent();
        }, 150);
    }

    btnZoomIn.addEventListener('click', () => changeZoom(zoom + ZOOM_STEP));
    btnZoomOut.addEventListener('click', () => changeZoom(zoom - ZOOM_STEP));

    bookContainer.addEventListener('wheel', (e) => {
        if (e.ctrlKey) {
            e.preventDefault();
            changeZoom(e.deltaY < 0 ? zoom + ZOOM_STEP : zoom - ZOOM_STEP);
        }
    }, {passive: false});

    // ===================== NAVEGACIÓN =====================
    function updateButtons() {
        if (isMobile) {
            btnPrev.disabled = currentPage <= 1;
            btnNext.disabled = currentPage >= totalPages;
        } else {
            const leftNum = currentPage % 2 === 0 ? currentPage - 1 : currentPage;
            btnPrev.disabled = leftNum <= 1;
            btnNext.disabled = leftNum + 1 >= totalPages;
        }
    }

    function wait(ms) {
        return new Promise(r => setTimeout(r, ms));
    }

    async function goNext() {
        if (isAnimating) return;
        if (isMobile) {
            if (currentPage >= totalPages) return;
            isAnimating = true;
            spreadEl.classList.add('flipping-next');
            await wait(380);
            currentPage++;
            await renderCurrent();
            spreadEl.classList.remove('flipping-next');
            isAnimating = false;
        } else {
            const leftNum = currentPage % 2 === 0 ? currentPage - 1 : currentPage;
            if (leftNum + 1 >= totalPages) return;
            isAnimating = true;
            spreadEl.classList.add('flipping-next');
            await wait(380);
            currentPage = leftNum + 2;
            await renderCurrent();
            spreadEl.classList.remove('flipping-next');
            isAnimating = false;
        }
        updateButtons();
    }

    async function goPrev() {
        if (isAnimating) return;
        if (isMobile) {
            if (currentPage <= 1) return;
            isAnimating = true;
            spreadEl.classList.add('flipping-prev');
            await wait(380);
            currentPage--;
            await renderCurrent();
            spreadEl.classList.remove('flipping-prev');
            isAnimating = false;
        } else {
            const leftNum = currentPage % 2 === 0 ? currentPage - 1 : currentPage;
            if (leftNum <= 1) return;
            isAnimating = true;
            spreadEl.classList.add('flipping-prev');
            await wait(380);
            currentPage = leftNum - 2;
            await renderCurrent();
            spreadEl.classList.remove('flipping-prev');
            isAnimating = false;
        }
        updateButtons();
    }

    btnNext.addEventListener('click', goNext);
    btnPrev.addEventListener('click', goPrev);

    // ===================== GESTOS TÁCTILES =====================
    let touchStartX = 0;
    let initialPinchDistance = null;
    let initialZoom = 1.0;

    bookContainer.addEventListener('touchstart', (e) => {
        if (e.touches.length === 1) {
            touchStartX = e.touches[0].screenX;
        } else if (e.touches.length === 2) {
            initialPinchDistance = Math.hypot(
                e.touches[0].pageX - e.touches[1].pageX,
                e.touches[0].pageY - e.touches[1].pageY
            );
            initialZoom = zoom;
        }
    }, {passive: true});

    bookContainer.addEventListener('touchmove', (e) => {
        if (e.touches.length === 2 && initialPinchDistance) {
            const currentDistance = Math.hypot(
                e.touches[0].pageX - e.touches[1].pageX,
                e.touches[0].pageY - e.touches[1].pageY
            );
            const scaleFactor = currentDistance / initialPinchDistance;
            const targetZoom = initialZoom * scaleFactor;

            spreadEl.style.transform = `scale(${scaleFactor})`;
            changeZoom(targetZoom);
        }
    }, {passive: true});

    bookContainer.addEventListener('touchend', (e) => {
        if (initialPinchDistance) {
            initialPinchDistance = null;
            spreadEl.style.transform = 'none';
            renderCurrent();
            return;
        }

        if (e.changedTouches.length === 1) {
            const touchEndX = e.changedTouches[0].screenX;
            const swipeX = touchEndX - touchStartX;

            if (Math.abs(swipeX) > 40) {
                if (swipeX < 0) goNext();
                else goPrev();
            }
        }
    }, {passive: true});

    btnBookmark.addEventListener('click', toggleBookmark);

    if (btnBookmarksList && bookmarksMenu) {
        btnBookmarksList.addEventListener('click', (e) => {
            e.stopPropagation();
            renderBookmarksMenu();

            const isVisible = bookmarksMenu.style.display === 'block';

            if (!isVisible) {
                bookmarksMenu.style.visibility = 'hidden';
                bookmarksMenu.style.display = 'block';

                const rect = btnBookmarksList.getBoundingClientRect();
                const menuWidth = bookmarksMenu.offsetWidth || 180;

                let leftPos = rect.right - menuWidth;
                let topPos = rect.bottom + 8;

                if (leftPos < 10) {
                    leftPos = Math.max(10, rect.left);
                }

                bookmarksMenu.style.position = 'fixed';
                bookmarksMenu.style.top = topPos + 'px';
                bookmarksMenu.style.left = leftPos + 'px';
                bookmarksMenu.style.zIndex = '99999';
                bookmarksMenu.style.visibility = 'visible';
            } else {
                bookmarksMenu.style.display = 'none';
            }
        });

        window.addEventListener('resize', () => {
            bookmarksMenu.style.display = 'none';
        });
    }

    document.addEventListener('click', () => {
        if (bookmarksMenu) bookmarksMenu.style.display = 'none';
    });

    // ===================== SALTO DIRECTO A PÁGINA =====================
    async function goToPage(targetPage) {
        let pageNum = parseInt(targetPage, 10);
        if (isNaN(pageNum) || pageNum < 1 || pageNum > totalPages || isAnimating) {
            inputPage.value = isMobile ? currentPage : (currentPage % 2 === 0 ? currentPage - 1 : currentPage);
            return;
        }

        if (!isMobile && pageNum > 1 && pageNum % 2 === 0) {
            pageNum = pageNum - 1;
        }

        currentPage = pageNum;
        await renderCurrent();
        updateButtons();
    }

    inputPage.addEventListener('keydown', (e) => {
        if (e.key === 'Enter') {
            e.preventDefault();
            inputPage.blur();
        }
    });

    inputPage.addEventListener('change', () => {
        goToPage(inputPage.value);
    });

    function getBookmarks() {
        try {
            const stored = localStorage.getItem(storageKey);
            return stored ? JSON.parse(stored) : [];
        } catch (e) {
            return [];
        }
    }

    function toggleBookmark() {
        let bookmarks = getBookmarks();
        const pageToBookmark = isMobile ? currentPage : (currentPage % 2 === 0 ? currentPage - 1 : currentPage);

        if (bookmarks.includes(pageToBookmark)) {
            bookmarks = bookmarks.filter(p => p !== pageToBookmark);
        } else {
            bookmarks.push(pageToBookmark);
            bookmarks.sort((a, b) => a - b);
        }

        try {
            localStorage.setItem(storageKey, JSON.stringify(bookmarks));
        } catch (e) {
            console.error('No se pudo guardar en LocalStorage:', e);
        }

        updateBookmarkState();
        renderBookmarksMenu();
    }

    function updateBookmarkState() {
        const bookmarks = getBookmarks();
        const activePage = isMobile ? currentPage : (currentPage % 2 === 0 ? currentPage - 1 : currentPage);
        const isBookmarked = bookmarks.includes(activePage);

        if (isBookmarked) {
            iconBookmark.setAttribute('fill', '#f59e0b');
            iconBookmark.setAttribute('stroke', '#f59e0b');
            btnBookmark.title = "Quitar de guardados";
        } else {
            iconBookmark.setAttribute('fill', 'none');
            iconBookmark.setAttribute('stroke', 'currentColor');
            btnBookmark.title = "Guardar esta página";
        }
    }

    function renderBookmarksMenu() {
        const bookmarks = getBookmarks();
        bookmarksMenu.innerHTML = '';

        if (bookmarks.length === 0) {
            const emptyItem = document.createElement('div');
            emptyItem.style.padding = '8px 12px';
            emptyItem.style.fontSize = '12px';
            emptyItem.style.color = '#888';
            emptyItem.textContent = 'Sin páginas guardadas';
            bookmarksMenu.appendChild(emptyItem);
            return;
        }

        bookmarks.forEach(page => {
            const item = document.createElement('div');
            item.style.padding = '6px 12px';
            item.style.fontSize = '13px';
            item.style.cursor = 'pointer';
            item.style.display = 'flex';
            item.style.justifyContent = 'space-between';
            item.style.alignItems = 'center';
            item.textContent = 'Página ' + page;

            item.addEventListener('mouseenter', () => item.style.background = '#f3f4f6');
            item.addEventListener('mouseleave', () => item.style.background = 'transparent');

            item.addEventListener('click', () => {
                bookmarksMenu.style.display = 'none';
                goToPage(page);
            });

            bookmarksMenu.appendChild(item);
        });
    }
})();
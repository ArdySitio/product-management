if (!sessionStorage.getItem('token')) {
    window.location.href = '/login';
}

const alertBox = document.getElementById('alert');
const formAlert = document.getElementById('formAlert');
const searchForm = document.getElementById('searchForm');
const productForm = document.getElementById('productForm');
const rows = document.getElementById('productRows');
const modal = new bootstrap.Modal(document.getElementById('productModal'));

let currentPage = 0;
let editingId = null;

async function loadProducts() {
    const params = new URLSearchParams({ page: currentPage, size: 10 });
    new FormData(searchForm).forEach((value, key) => {
        if (value.trim()) {
            params.append(key, value.trim());
        }
    });

    try {
        const result = await api(`/api/products/search?${params}`);
        // The last item of the last page may have just been deleted.
        if (currentPage > 0 && currentPage >= result.totalPages) {
            currentPage--;
            return loadProducts();
        }
        renderRows(result.content);
        document.getElementById('pageInfo').textContent =
            `Page ${result.totalPages ? result.page + 1 : 0} of ${result.totalPages} (${result.totalElements} products)`;
        document.getElementById('previousButton').disabled = result.page === 0;
        document.getElementById('nextButton').disabled = result.page + 1 >= result.totalPages;
    } catch (error) {
        showAlert(alertBox, error.message);
    }
}

// textContent is used everywhere so product data is never interpreted as HTML.
function renderRows(products) {
    rows.replaceChildren();
    if (!products.length) {
        const cell = rows.insertRow().insertCell();
        cell.colSpan = 6;
        cell.className = 'text-center text-muted py-4';
        cell.textContent = 'No products found';
        return;
    }
    products.forEach(product => {
        const row = rows.insertRow();
        row.insertCell().textContent = product.id;
        row.insertCell().textContent = product.name;
        row.insertCell().textContent = product.description || '-';
        const price = row.insertCell();
        price.className = 'text-end';
        price.textContent = Number(product.price).toLocaleString(undefined, { minimumFractionDigits: 2 });
        row.insertCell().textContent = new Date(product.createdAt).toLocaleString();

        const actions = row.insertCell();
        actions.className = 'text-end text-nowrap';
        actions.append(
            actionButton('Edit', 'btn-outline-primary', () => openForm(product)),
            actionButton('Delete', 'btn-outline-danger ms-2', () => deleteProduct(product)));
    });
}

function actionButton(label, style, onClick) {
    const button = document.createElement('button');
    button.type = 'button';
    button.className = `btn btn-sm ${style}`;
    button.textContent = label;
    button.addEventListener('click', onClick);
    return button;
}

function openForm(product) {
    editingId = product?.id ?? null;
    productForm.reset();
    clearFieldErrors(productForm);
    hideAlert(formAlert);
    document.getElementById('modalTitle').textContent = product ? 'Edit product' : 'Add product';
    if (product) {
        productForm.elements.name.value = product.name;
        productForm.elements.description.value = product.description || '';
        productForm.elements.price.value = product.price;
    }
    modal.show();
}

async function deleteProduct(product) {
    if (!confirm(`Delete "${product.name}"?`)) {
        return;
    }
    try {
        await api(`/api/products/${product.id}`, { method: 'DELETE' });
        showAlert(alertBox, 'Product deleted', 'success');
        await loadProducts();
    } catch (error) {
        showAlert(alertBox, error.message);
    }
}

productForm.addEventListener('submit', async event => {
    event.preventDefault();
    clearFieldErrors(productForm);
    hideAlert(formAlert);

    const body = JSON.stringify({
        name: productForm.elements.name.value,
        description: productForm.elements.description.value,
        price: productForm.elements.price.value || null
    });
    try {
        await api(editingId ? `/api/products/${editingId}` : '/api/products',
            { method: editingId ? 'PUT' : 'POST', body });
        modal.hide();
        showAlert(alertBox, 'Product saved', 'success');
        await loadProducts();
    } catch (error) {
        showAlert(formAlert, error.message);
        showFieldErrors(productForm, error.fields || {});
    }
});

searchForm.addEventListener('submit', event => {
    event.preventDefault();
    currentPage = 0;
    hideAlert(alertBox);
    loadProducts();
});

searchForm.addEventListener('reset', () => {
    currentPage = 0;
    hideAlert(alertBox);
    // Wait until the inputs are actually cleared.
    setTimeout(loadProducts);
});

document.getElementById('addButton').addEventListener('click', () => openForm(null));
document.getElementById('previousButton').addEventListener('click', () => { currentPage--; loadProducts(); });
document.getElementById('nextButton').addEventListener('click', () => { currentPage++; loadProducts(); });
document.getElementById('logoutButton').addEventListener('click', logout);
document.getElementById('currentUser').textContent = sessionStorage.getItem('username') || '';

loadProducts();

const form = document.getElementById('product-form');
const saveButton = document.getElementById('save-button');
const cancelButton = document.getElementById('cancel-button');
const formError = document.getElementById('form-error');
const rows = document.getElementById('local-rows');
const localCount = document.getElementById('local-count');
const partnerGrid = document.getElementById('partner-grid');
const partnerAlert = document.getElementById('partner-alert');
const partnerInfo = document.getElementById('partner-info');
const partnerStatus = document.getElementById('partner-status');
const partnerStatusText = document.getElementById('partner-status-text');
const toast = document.getElementById('toast');

const money = new Intl.NumberFormat('pl-PL', { style: 'currency', currency: 'PLN' });

class ApiError extends Error {
  constructor(message, fieldErrors) {
    super(message);
    this.fieldErrors = fieldErrors || {};
  }
}

async function api(url, options = {}) {
  const response = await fetch(url, {
    ...options,
    headers: { 'Content-Type': 'application/json', Accept: 'application/json', ...(options.headers || {}) }
  });
  if (response.status === 204) {
    return null;
  }
  const body = await response.json().catch(() => null);
  if (!response.ok) {
    throw new ApiError(body?.message || `Request failed (${response.status})`, body?.fieldErrors);
  }
  return body;
}

function el(tag, props = {}, ...children) {
  const node = Object.assign(document.createElement(tag), props);
  children.flat().forEach(child => node.append(child instanceof Node ? child : document.createTextNode(child ?? '')));
  return node;
}

function notify(message) {
  toast.textContent = message;
  toast.hidden = false;
  clearTimeout(notify.timer);
  notify.timer = setTimeout(() => { toast.hidden = true; }, 2500);
}

function resetForm() {
  form.reset();
  form.elements.id.value = '';
  saveButton.textContent = 'Add product';
  cancelButton.hidden = true;
  clearErrors();
}

function clearErrors() {
  formError.hidden = true;
  form.querySelectorAll('input').forEach(input => input.classList.remove('invalid'));
}

function showErrors(error) {
  formError.textContent = Object.values(error.fieldErrors).join(' · ') || error.message;
  formError.hidden = false;
  Object.keys(error.fieldErrors).forEach(field => form.elements[field]?.classList.add('invalid'));
}

function startEdit(product) {
  form.elements.id.value = product.id;
  form.elements.name.value = product.name;
  form.elements.description.value = product.description || '';
  form.elements.price.value = product.price;
  saveButton.textContent = 'Save changes';
  cancelButton.hidden = false;
  clearErrors();
  form.elements.name.focus();
}

async function removeProduct(product) {
  if (!confirm(`Delete "${product.name}"?`)) {
    return;
  }
  try {
    await api(`/api/products/${product.id}`, { method: 'DELETE' });
    notify('Product deleted');
    if (form.elements.id.value === String(product.id)) {
      resetForm();
    }
    await loadLocal();
  } catch (error) {
    notify(error.message);
  }
}

async function loadLocal() {
  const products = await api('/api/products');
  localCount.textContent = products.length;
  rows.replaceChildren();
  if (!products.length) {
    rows.append(el('tr', {}, el('td', { colSpan: 5, className: 'empty' }, 'No products yet. Add the first one above.')));
    return;
  }
  products.forEach(product => {
    const edit = el('button', { type: 'button', className: 'link', onclick: () => startEdit(product) }, 'Edit');
    const remove = el('button', { type: 'button', className: 'danger', onclick: () => removeProduct(product) }, 'Delete');
    rows.append(el('tr', {},
      el('td', {}, String(product.id)),
      el('td', {}, el('strong', {}, product.name)),
      el('td', { className: 'muted' }, product.description || '—'),
      el('td', { className: 'right' }, money.format(product.price)),
      el('td', { className: 'actions' }, edit, remove)
    ));
  });
}

function setStatus(state, text) {
  partnerStatus.className = `partner-status ${state}`;
  partnerStatusText.textContent = text;
}

async function loadPartner() {
  partnerAlert.hidden = true;
  try {
    const data = await api('/api/external/products');
    const time = data.fetchedAt ? new Date(data.fetchedAt).toLocaleTimeString() : null;
    if (data.available) {
      setStatus('online', 'Partner online');
      partnerInfo.textContent = `Received from the partner's REST API at ${time}.`;
    } else if (data.stale) {
      setStatus('stale', 'Partner offline – cached data');
      partnerAlert.className = 'alert warn';
      partnerAlert.textContent = `${data.message}. Last successful update: ${time}.`;
      partnerAlert.hidden = false;
    } else {
      setStatus('offline', 'Partner offline');
      partnerAlert.className = 'alert';
      partnerAlert.textContent = `${data.message}. Our catalogue keeps working normally.`;
      partnerAlert.hidden = false;
    }
    renderPartner(data.products);
  } catch (error) {
    setStatus('offline', 'Partner offline');
    partnerAlert.className = 'alert';
    partnerAlert.textContent = 'External data is unavailable right now.';
    partnerAlert.hidden = false;
    renderPartner([]);
  }
}

function renderPartner(products) {
  partnerGrid.replaceChildren();
  if (!products.length) {
    partnerGrid.append(el('p', { className: 'muted' }, 'No partner products to show.'));
    return;
  }
  products.forEach(product => {
    partnerGrid.append(el('article', { className: 'card' },
      el('span', { className: 'origin' }, 'partner'),
      el('h3', {}, product.name),
      el('p', {}, product.description || ''),
      el('div', { className: 'price' }, money.format(product.price ?? 0))
    ));
  });
}

form.addEventListener('submit', async event => {
  event.preventDefault();
  clearErrors();
  const id = form.elements.id.value;
  const priceValue = form.elements.price.value;
  const payload = {
    name: form.elements.name.value,
    description: form.elements.description.value,
    price: priceValue === '' ? null : Number(priceValue)
  };
  try {
    await api(id ? `/api/products/${id}` : '/api/products', { method: id ? 'PUT' : 'POST', body: JSON.stringify(payload) });
    notify(id ? 'Product updated' : 'Product added');
    resetForm();
    await loadLocal();
  } catch (error) {
    if (error instanceof ApiError) {
      showErrors(error);
    } else {
      notify('Could not save the product');
    }
  }
});

cancelButton.addEventListener('click', resetForm);
document.getElementById('refresh-button').addEventListener('click', loadPartner);

loadLocal().catch(() => rows.replaceChildren(el('tr', {}, el('td', { colSpan: 5, className: 'empty' }, 'Could not load products.'))));
loadPartner();
setInterval(loadPartner, 30000);

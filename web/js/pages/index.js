/** Список разделов и права доступа. */

import overview from './overview.js';
import catalog from './catalog.js';
import copies from './copies.js';
import issue from './issue.js';
import returnPage from './return.js';
import history from './history.js';
import readers from './readers.js';
import halls from './halls.js';
import home from './home.js';
import readerCatalog from './reader-catalog.js';

export const pages = [
    overview,
    catalog,
    copies,
    issue,
    returnPage,
    history,
    readers,
    halls,
    home,
    readerCatalog
];

export function pagesForRole(role) {
    return pages.filter((page) => page.roles.includes(role));
}

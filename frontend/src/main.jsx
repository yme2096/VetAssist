import {prunePrivateDrafts} from './components/PrivateDraft';
import {startOfflineSupport} from './services/offlineProtocols';
import React from 'react';
import { createRoot } from 'react-dom/client';
import { BrowserRouter } from 'react-router-dom';
import App from './App';
import './styles.css';
import './styles/workspace.css';
// Recover a client route when a static host serves its custom 404 page.
if(location.hash.startsWith('#va-route=')){
  try{
    const route=decodeURIComponent(location.hash.slice(10));
    if(route.startsWith('/')&&!route.startsWith('//')&&!route.includes('\\')&&route.length<4096&&new URL(route,location.origin).origin===location.origin)
      history.replaceState(history.state,'',route);
    else history.replaceState(history.state,'','/');
  }catch{history.replaceState(history.state,'','/')}
}
createRoot(document.getElementById('root')).render(<React.StrictMode><BrowserRouter><App /></BrowserRouter></React.StrictMode>);

prunePrivateDrafts();
startOfflineSupport();

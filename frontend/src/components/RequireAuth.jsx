import {Navigate,useLocation} from 'react-router-dom';
import {useAuth} from '../context/AuthContext';
export default function RequireAuth({children,roles}){const {user,loading}=useAuth(),location=useLocation();if(loading)return <p className="notice">Checking your session…</p>;if(!user)return <Navigate to="/login" replace state={{from:location.pathname}}/>;if(roles&&!roles.includes(user.role))return <Navigate to={user.role==='VETERINARIAN'?'/veterinarian-pending':'/'} replace/>;return children}

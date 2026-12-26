import {createContext,useContext,useEffect,useState} from 'react';
import {authApi} from '../services/api';
import {clearPendingSubmissions} from '../services/useReadySubmission';
import {clearPrivateDrafts} from '../components/PrivateDraft';

const AuthContext=createContext(null);
export function AuthProvider({children}){
  const [user,setUser]=useState(null),[loading,setLoading]=useState(true);
  const [sessionUnavailable,setSessionUnavailable]=useState(false),[restoreAttempt,setRestoreAttempt]=useState(0);
  useEffect(()=>{
    let active=true;
    async function restore(){
      const token=sessionStorage.getItem('vetassist.refresh');
      if(!token){if(active)setLoading(false);return}
      try{
        const {data}=await authApi.refresh(token);
        if(active){authApi.saveSession(data);setUser(data.user);setSessionUnavailable(false)}
      }catch(e){
        // A temporary outage must not destroy a valid session.
        if(e.response?.status===401||e.response?.status===403){
          sessionStorage.removeItem('vetassist.access');sessionStorage.removeItem('vetassist.refresh');
          if(active)setSessionUnavailable(false);
        }else if(active)setSessionUnavailable(true);
      }finally{if(active)setLoading(false)}
    }
    restore();
    window.addEventListener('online',restore);
    return()=>{active=false;window.removeEventListener('online',restore)};
  },[restoreAttempt]);
  const login=async credentials=>{const {data}=await authApi.login(credentials);authApi.saveSession(data);setUser(data.user);setSessionUnavailable(false);return data.user};
  const register=async(data,veterinarian=false)=>{
    const res=veterinarian?await authApi.registerVeterinarian(data):await authApi.registerFarmer(data);
    if(res.data.verificationRequired)return {verificationRequired:true,email:res.data.email};
    authApi.saveSession(res.data);setUser(res.data.user);return res.data.user;
  };
  const logout=async()=>{
    const refresh=sessionStorage.getItem('vetassist.refresh');
    try{if(refresh)await authApi.logout(refresh)}
    finally{
      clearPrivateDrafts();clearPendingSubmissions();
      for(let i=sessionStorage.length-1;i>=0;i--){const k=sessionStorage.key(i);if(k?.startsWith('vetassist.submission.farmer.')||k?.startsWith('vetassist.submission.case-message.')||k?.startsWith('vetassist.case-pending.'))sessionStorage.removeItem(k)}
      sessionStorage.removeItem('vetassist.access');sessionStorage.removeItem('vetassist.refresh');setUser(null);setSessionUnavailable(false);
    }
  };
  return <AuthContext.Provider value={{user,loading,sessionUnavailable,retrySession:()=>{setLoading(true);setRestoreAttempt(n=>n+1)},login,register,logout}}>{children}</AuthContext.Provider>;
}
export const useAuth=()=>useContext(AuthContext);

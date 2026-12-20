import {createContext,useContext,useState,useEffect} from 'react';
import {translations} from '../i18n/translations';
const LanguageContext=createContext();
export function LanguageProvider({children}){const [language,setLanguage]=useState(localStorage.getItem('vetassist-language')==='te'?'te':'en'); useEffect(()=>{document.documentElement.lang=language},[language]); const change=l=>{setLanguage(l);localStorage.setItem('vetassist-language',l)};return <LanguageContext.Provider value={{language,setLanguage:change,t:translations[language]}}>{children}</LanguageContext.Provider>}
export const useLanguage=()=>useContext(LanguageContext);
